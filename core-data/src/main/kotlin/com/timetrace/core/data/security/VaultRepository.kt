package com.timetrace.core.data.security

import android.content.Context
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.KeyStore
import java.util.Base64
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * A separate DataStore file, not `timetrace_settings`: vault metadata is security state, and
 * keeping it out of the preferences file means resetting the vault and forgetting a theme are two
 * independent operations with two independent files.
 */
private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "timetrace_vault")

sealed interface VaultStatus {
    /** Nothing on disk yet. The only legal entry point is [VaultRepository.setup]. */
    data object NotConfigured : VaultStatus

    /** A vault exists but the session key is not in memory. */
    data object Locked : VaultStatus

    /** [VaultRepository.sessionKey] is non-null; private note fields may be encrypted/decrypted. */
    data object Unlocked : VaultStatus
}

data class VaultState(
    val status: VaultStatus,
    val biometricEnabled: Boolean = false,
    val autoLockMinutes: Int = VaultRepository.DEFAULT_AUTO_LOCK_MINUTES,
    val passphraseRequired: Boolean = false
)

/**
 * The wrapped parameters a backup carries so another device can unlock with the same passphrase.
 *
 * Nothing here is a plaintext key: [wrappedKey] is the vault key sealed under a key derived from
 * the user's passphrase, and [wrappedKeyRecovery] is the same vault key sealed under the recovery
 * code. Writing both is what makes "restore on a new phone" work without ever storing the vault
 * key itself.
 */
data class VaultMeta(
    val iterations: Int,
    val saltB64: String,
    val wrappedKey: String,
    val recoveryIterations: Int,
    val recoverySaltB64: String,
    val wrappedKeyRecovery: String
)

/**
 * The vault state machine: where the vault key lives, when it is in memory, and how it is wrapped.
 *
 * Layout of the state, and why it matters for the threat model in `docs/时迹-隐私加密方案.md`:
 *  - on disk only the *wrapped* vault key is stored, never the key itself;
 *  - [sessionKey] is the only plaintext copy and it lives in RAM only;
 *  - [lock] wipes it, so "the phone was taken while the app was backgrounded" is back to
 *    "an attacker has ciphertext".
 *
 * Every Keystore and DataStore call is wrapped in `runCatching`: a key can legitimately disappear
 * (new fingerprint enrolled, screen lock removed, app restored to another device) and the correct
 * reaction is to fall back to the passphrase, not to crash the settings screen.
 */
class VaultRepository(
    context: Context,
    /**
     * KDF work factor for newly written wrappings. Existing vaults keep the iteration count stored
     * next to their salt, so this only affects setup/reset/change. Tests construct with 1000.
     */
    private val iterations: Int = VaultCrypto.ITERATIONS,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {

    private val store = context.applicationContext.vaultDataStore

    private val _state = MutableStateFlow(VaultState(VaultStatus.NotConfigured))

    /** Observed by the UI and by the privacy screen; never mutable from outside. */
    val state: StateFlow<VaultState> = _state.asStateFlow()

    /** The unwrapped AES-256 vault key, or null while [VaultStatus.Locked]. */
    @Volatile
    var sessionKey: ByteArray? = null
        private set

    /**
     * Monotonic timestamp of the last activity, for [autoLockIfIdle]. `elapsedRealtime` is used
     * rather than wall-clock so changing the device clock cannot keep the vault open forever.
     */
    @Volatile
    private var lastActiveAt: Long = 0L

    /** Cached so [biometricCipher] can stay non-suspending on the UI thread. */
    @Volatile
    private var biometricIvB64: String? = null

    @Volatile
    private var lastPassphraseUseAt: Long = 0L

    /**
     * Incremented by every forced lock. A slow PBKDF2 unlock captures it before deriving and
     * refuses to install its key if a lock landed in between — otherwise "lock on background"
     * racing with a fingerprint unlock could leave the vault open after the user locked it.
     */
    private val lockEpoch = AtomicLong(0L)

    /** Serialises the slow PBKDF2 paths; two concurrent unlocks must not install two sessions. */
    private val mutex = Mutex()

    init {
        // The first read is asynchronous, so `state` starts at NotConfigured and settles on the
        // real value a moment later. Nothing accepts a passphrase before that read anyway:
        // setup() re-reads DataStore and unlock() fails on missing metadata.
        scope.launch { hydrate() }
    }

    // ---- configuration ---------------------------------------------------------------

    /** First-run only. Returns the recovery code to show the user, or null if already set up. */
    suspend fun setup(passphrase: CharArray): String? {
        return mutex.withLock {
            val prefs = readPrefs() ?: return@withLock null
            // Never overwrite an existing vault here. That would destroy a vault the user may
            // still recover with their password or recovery code.
            if (isConfigured(prefs)) return@withLock null

            val vaultKey = VaultCrypto.randomBytes(VaultCrypto.KEY_BYTES)
            val code = rewrapWithNewPassphrase(vaultKey, passphrase, System.currentTimeMillis())
            if (code == null) {
                VaultCrypto.wipe(vaultKey)
                return@withLock null
            }
            installSession(vaultKey)
            recordPassphraseUse()
            code
        }
    }

    /** Derives the KEK from [passphrase] and unwraps the stored vault key. */
    suspend fun unlock(passphrase: CharArray): Boolean {
        return mutex.withLock {
            val epoch = lockEpoch.get()
            val prefs = readPrefs() ?: return@withLock false
            val vaultKey = unwrapVault(prefs, passphrase) ?: return@withLock false
            if (lockEpoch.get() != epoch) {
                VaultCrypto.wipe(vaultKey)
                return@withLock false
            }
            installSession(vaultKey)
            recordPassphraseUse()
            true
        }
    }

    /** Same as [unlock] but the second wrapping is opened with the recovery-code passphrase. */
    suspend fun unlockWithRecoveryCode(code: String): Boolean {
        return mutex.withLock {
            val epoch = lockEpoch.get()
            val prefs = readPrefs() ?: return@withLock false
            val vaultKey = unwrapRecovery(prefs, code) ?: return@withLock false
            if (lockEpoch.get() != epoch) {
                VaultCrypto.wipe(vaultKey)
                return@withLock false
            }
            installSession(vaultKey)
            true
        }
    }

    /**
     * Re-wraps the existing vault key under [newPassphrase] using [code], and issues a fresh
     * recovery code. The vault key itself does not change, so already-encrypted notes stay
     * readable.
     */
    suspend fun resetWithRecoveryCode(code: String, newPassphrase: CharArray): String? {
        return mutex.withLock {
            val epoch = lockEpoch.get()
            val prefs = readPrefs() ?: return@withLock null
            val vaultKey = unwrapRecovery(prefs, code) ?: return@withLock null
            if (lockEpoch.get() != epoch) {
                VaultCrypto.wipe(vaultKey)
                return@withLock null
            }
            val newCode = rewrapWithNewPassphrase(vaultKey, newPassphrase, createdAt(prefs))
            if (newCode == null) {
                VaultCrypto.wipe(vaultKey)
                return@withLock null
            }
            installSession(vaultKey)
            newCode
        }
    }

    /**
     * Verifies [old] against the stored wrapping, then re-wraps under [new] and rotates the
     * recovery code. Returns the new recovery code, or null when [old] is wrong.
     *
     * The vault key is wiped on every failure path so a failed attempt never leaves a stray copy
     * of the key in the heap.
     */
    suspend fun changePassphrase(old: CharArray, new: CharArray): String? {
        return mutex.withLock {
            val epoch = lockEpoch.get()
            val prefs = readPrefs() ?: return@withLock null
            val vaultKey = unwrapVault(prefs, old) ?: return@withLock null
            if (lockEpoch.get() != epoch) {
                VaultCrypto.wipe(vaultKey)
                return@withLock null
            }
            val newCode = rewrapWithNewPassphrase(vaultKey, new, createdAt(prefs))
            if (newCode == null) {
                VaultCrypto.wipe(vaultKey)
                return@withLock null
            }
            installSession(vaultKey)
            recordPassphraseUse()
            newCode
        }
    }

    // ---- backup / import -------------------------------------------------------------

    /**
     * The wrapped parameters a backup needs. Suspends on DataStore only.
     *
     * Returns null when the vault was never configured, and also when configured metadata is
     * incomplete — a configured vault always has both wrappings, so a partial read means the file
     * was tampered with and there is nothing safe to export.
     */
    suspend fun exportMeta(): VaultMeta? {
        val prefs = readPrefs() ?: return null
        if (!isConfigured(prefs)) return null
        return VaultMeta(
            iterations = prefs[KEY_ITERATIONS] ?: return null,
            saltB64 = prefs[KEY_SALT] ?: return null,
            wrappedKey = prefs[KEY_WRAPPED_KEY] ?: return null,
            recoveryIterations = prefs[KEY_RECOVERY_ITERATIONS] ?: return null,
            recoverySaltB64 = prefs[KEY_RECOVERY_SALT] ?: return null,
            wrappedKeyRecovery = prefs[KEY_WRAPPED_RECOVERY] ?: return null
        )
    }

    /**
     * Replaces the local vault with the wrappings from a backup and leaves it [VaultStatus.Locked]
     * — the next unlock must use the passphrase the backup was made with. Deliberately does not
     * verify any passphrase: the importer has none to give, and a wrong backup simply fails to
     * unlock later rather than corrupting anything.
     *
     * The local biometric wrapping is dropped: it was produced by this device's Keystore key over
     * a *different* vault key, and keeping it would make fingerprint unlock produce a key that
     * decrypts nothing.
     */
    suspend fun adoptFromBackup(meta: VaultMeta): Boolean {
        return mutex.withLock {
            if (meta.iterations <= 0 || meta.recoveryIterations <= 0) return@withLock false
            if (meta.wrappedKey.isBlank() || meta.wrappedKeyRecovery.isBlank()) return@withLock false
            if (unb64(meta.saltB64) == null || unb64(meta.recoverySaltB64) == null) return@withLock false

            // The old session belongs to the vault being replaced; do not keep it alive.
            lockEpoch.incrementAndGet()
            clearSession()

            val persisted = runCatching {
                store.edit { prefs ->
                    prefs[KEY_SALT] = meta.saltB64
                    prefs[KEY_ITERATIONS] = meta.iterations
                    prefs[KEY_WRAPPED_KEY] = meta.wrappedKey
                    prefs[KEY_RECOVERY_SALT] = meta.recoverySaltB64
                    prefs[KEY_RECOVERY_ITERATIONS] = meta.recoveryIterations
                    prefs[KEY_WRAPPED_RECOVERY] = meta.wrappedKeyRecovery
                    prefs[KEY_CREATED_AT] = System.currentTimeMillis()
                    prefs[KEY_LAST_PASSPHRASE_UNLOCK] = 0L
                    prefs.remove(KEY_BIOMETRIC_WRAPPED)
                    prefs.remove(KEY_BIOMETRIC_IV)
                }
            }.isSuccess
            lastPassphraseUseAt = 0L

            biometricIvB64 = null
            runCatching { keystore().deleteEntry(BIOMETRIC_ALIAS) }

            _state.update {
                it.copy(
                    // If the write failed the local vault is unchanged; reflect whatever is
                    // actually on disk rather than claiming the import landed.
                    status = if (persisted || it.status != VaultStatus.NotConfigured) {
                        VaultStatus.Locked
                    } else {
                        VaultStatus.NotConfigured
                    },
                    biometricEnabled = false,
                    passphraseRequired = true
                )
            }
            persisted
        }
    }

    // ---- session / auto-lock ---------------------------------------------------------

    /** Drops the session key and returns the state machine to Locked. Safe to call repeatedly. */
    fun lock() {
        lockEpoch.incrementAndGet()
        clearSession()
        if (_state.value.status != VaultStatus.NotConfigured) {
            _state.update {
                it.copy(status = VaultStatus.Locked, passphraseRequired = passphraseExpiredNow())
            }
        }
    }

    /** Records user activity for [autoLockIfIdle]; a no-op when nothing is unlocked. */
    fun touch() {
        if (sessionKey != null) lastActiveAt = SystemClock.elapsedRealtime()
    }

    /**
     * Locks when the session has been idle for [idleSeconds]. MainActivity calls this when it
     * loses foreground; a session that was never touched counts as idle.
     */
    suspend fun autoLockIfIdle(idleSeconds: Int = DEFAULT_AUTO_LOCK_SECONDS) {
        refreshPassphraseRequirement()
        if (sessionKey == null) return
        val last = lastActiveAt
        val idleMillis = SystemClock.elapsedRealtime() - last
        if (last <= 0L || idleMillis >= idleSeconds * 1000L) lock()
    }

    /** Rechecks the 72-hour password rule when the privacy screen returns to foreground. */
    fun refreshPassphraseRequirement() {
        if (_state.value.status == VaultStatus.NotConfigured) return
        _state.update { it.copy(passphraseRequired = passphraseExpiredNow()) }
    }

    // ---- biometric -------------------------------------------------------------------

    /**
     * How many system authentication prompts (fingerprint / face) are on screen right now.
     *
     * The prompt is often its own window on top of the Activity, which stops it. The shell's
     * 0.9.1 rule is "stopping means lock", so without this counter the session key was wiped
     * the moment the prompt appeared — the fingerprint then succeeded and the wrap that needs
     * the session key failed, i.e. the "校验通过却提示开启失败" bug. The guard is a counter
     * rather than a boolean because unlock and enrollment can overlap on a slow device.
     */
    private val authPrompts = AtomicInteger(0)

    val isAuthPromptActive: Boolean get() = authPrompts.get() > 0

    fun beginAuthPrompt() {
        authPrompts.incrementAndGet()
    }

    fun endAuthPrompt() {
        authPrompts.updateAndGet { current -> if (current > 0) current - 1 else 0 }
    }

    /**
     * Wraps the session key with a Keystore key that requires user authentication, enabling the
     * fingerprint path. Returns false whenever the Keystore refuses the operation.
     *
     * Note for the UI: a key created with `setUserAuthenticationRequired(true)` cannot perform
     * `doFinal` without an authenticated session, so this direct attempt normally fails unless it
     * happens right after authentication. The intended path is [biometricEnrollmentCipher] +
     * `BiometricPrompt.CryptoObject` + [completeBiometricEnrollment].
     */
    suspend fun enableBiometric(): Boolean {
        return mutex.withLock {
            val vaultKey = sessionKey ?: return@withLock false
            runCatching {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, biometricKey())
                storeBiometricWrapping(cipher, vaultKey)
                true
            }.getOrDefault(false)
        }
    }

    /**
     * An ENCRYPT_MODE cipher for enrollment. Hand it to `BiometricPrompt.CryptoObject`; after the
     * prompt succeeds, call [completeBiometricEnrollment] with the same cipher instance.
     *
     * No AAD here on purpose: with an auth-required Keystore key, the first data operation
     * (`updateAAD` included) starts the Keystore operation and asks it for an authentication
     * token. Doing that before the prompt fails with `Key user not authenticated`, and the
     * failure is only reported later, by `doFinal`, as an `IllegalBlockSizeException` — which
     * is exactly the "指纹校验通过却提示开启失败" bug. AAD is added after authentication.
     */
    fun biometricEnrollmentCipher(): Cipher? = runCatching {
        Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, biometricKey())
        }
    }.getOrNull()

    /** Persists the vault key as wrapped by an authenticated [biometricEnrollmentCipher]. */
    suspend fun completeBiometricEnrollment(cipher: Cipher): Boolean {
        return mutex.withLock {
            val vaultKey = sessionKey ?: return@withLock false
            runCatching {
                storeBiometricWrapping(cipher, vaultKey)
                true
            }.getOrDefault(false)
        }
    }

    /**
     * A DECRYPT_MODE cipher over the stored wrapping, ready for `BiometricPrompt.CryptoObject`.
     *
     * Returns null when there is no stored IV. If the Keystore key is gone or was invalidated
     * (new fingerprint enrolled, screen lock removed, app restored elsewhere), the stale wrapping
     * is forgotten and null is returned so the UI falls back to the passphrase.
     */
    fun biometricCipher(): Cipher? {
        if (_state.value.passphraseRequired) return null
        val ivB64 = biometricIvB64 ?: return null
        val key = runCatching { existingBiometricKey() }.getOrNull()
        if (key == null) {
            forgetBiometricAsync()
            return null
        }
        val cipher = runCatching {
            Cipher.getInstance(TRANSFORMATION).apply {
                init(
                    Cipher.DECRYPT_MODE,
                    key,
                    GCMParameterSpec(VaultCrypto.TAG_BITS, Base64.getDecoder().decode(ivB64))
                )
                // AAD is added by unlockWithBiometric(), after the prompt — see
                // biometricEnrollmentCipher for why it cannot happen here.
            }
        }.getOrNull()
        if (cipher == null) forgetBiometricAsync()
        return cipher
    }

    /** Completes a `BiometricPrompt` unlock with the cipher returned by [biometricCipher]. */
    suspend fun unlockWithBiometric(cipher: Cipher): Boolean {
        return mutex.withLock {
            if (_state.value.passphraseRequired) return@withLock false
            val prefs = readPrefs() ?: return@withLock false
            val wrapped = unb64(prefs[KEY_BIOMETRIC_WRAPPED]) ?: return@withLock false
            // AAD after authentication; see biometricEnrollmentCipher.
            val vaultKey = runCatching {
                cipher.updateAAD(AAD_BIOMETRIC_BYTES)
                cipher.doFinal(wrapped)
            }.getOrNull()
            if (vaultKey == null || vaultKey.size != VaultCrypto.KEY_BYTES) {
                // The cipher and the stored wrapping disagree — the Keystore key changed under
                // us. Drop the binding; the passphrase still works.
                VaultCrypto.wipe(vaultKey)
                forgetBiometric()
                return@withLock false
            }
            installSession(vaultKey)
            true
        }
    }

    /** Removes the biometric wrapping and the Keystore key. The session stays as it is. */
    suspend fun disableBiometric() {
        mutex.withLock { forgetBiometric() }
    }

    // ---- internals -------------------------------------------------------------------

    private suspend fun hydrate() {
        val prefs = readPrefs() ?: return
        val iv = prefs[KEY_BIOMETRIC_IV]
        biometricIvB64 = iv
        val biometric = prefs[KEY_BIOMETRIC_WRAPPED] != null && iv != null
        lastPassphraseUseAt = prefs[KEY_LAST_PASSPHRASE_UNLOCK] ?: 0L
        val status = when {
            // setup() may have completed while the first read was in flight.
            sessionKey != null -> VaultStatus.Unlocked
            isConfigured(prefs) -> VaultStatus.Locked
            else -> VaultStatus.NotConfigured
        }
        val lastPassphraseUse = prefs[KEY_LAST_PASSPHRASE_UNLOCK] ?: 0L
        _state.update {
            it.copy(
                status = status,
                biometricEnabled = biometric,
                passphraseRequired = isPassphraseExpired(lastPassphraseUse, System.currentTimeMillis())
            )
        }
    }

    private suspend fun recordPassphraseUse() {
        val now = System.currentTimeMillis()
        lastPassphraseUseAt = now
        runCatching { store.edit { it[KEY_LAST_PASSPHRASE_UNLOCK] = now } }
        _state.update { it.copy(passphraseRequired = false) }
    }

    private fun passphraseExpiredNow(): Boolean =
        isPassphraseExpired(lastPassphraseUseAt, System.currentTimeMillis())

    private fun installSession(key: ByteArray) {
        val previous = sessionKey
        sessionKey = key
        if (previous !== null && previous !== key) VaultCrypto.wipe(previous)
        lastActiveAt = SystemClock.elapsedRealtime()
        _state.update { it.copy(status = VaultStatus.Unlocked) }
    }

    private fun clearSession() {
        val previous = sessionKey
        sessionKey = null
        VaultCrypto.wipe(previous)
        lastActiveAt = 0L
    }

    /** Derives with [passphrase], seals [vaultKey], and persists both wrappings. */
    private suspend fun rewrapWithNewPassphrase(
        vaultKey: ByteArray,
        newPassphrase: CharArray,
        createdAt: Long
    ): String? {
        val salt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
        val wrapped = runCatching {
            wrap(vaultKey, newPassphrase, salt, AAD_VAULT_BYTES)
        }.getOrNull() ?: return null

        val recoveryCode = VaultCrypto.generateRecoveryCode()
        val recoverySalt = VaultCrypto.randomBytes(VaultCrypto.SALT_BYTES)
        val recoveryChars = VaultCrypto.normalizeRecoveryCode(recoveryCode).toCharArray()
        val wrappedRecovery = try {
            runCatching { wrap(vaultKey, recoveryChars, recoverySalt, AAD_RECOVERY_BYTES) }.getOrNull()
        } finally {
            recoveryChars.fill('\u0000')
        }
        if (wrappedRecovery == null) return null

        return runCatching {
            store.edit { prefs ->
                prefs[KEY_SALT] = b64(salt)
                prefs[KEY_ITERATIONS] = iterations
                prefs[KEY_WRAPPED_KEY] = wrapped
                prefs[KEY_RECOVERY_SALT] = b64(recoverySalt)
                prefs[KEY_RECOVERY_ITERATIONS] = iterations
                prefs[KEY_WRAPPED_RECOVERY] = wrappedRecovery
                prefs[KEY_CREATED_AT] = createdAt
            }
            recoveryCode
        }.getOrNull()
    }

    private fun wrap(vaultKey: ByteArray, passphrase: CharArray, salt: ByteArray, aad: ByteArray): String {
        val kek = VaultCrypto.deriveKek(passphrase, salt, iterations)
        return try {
            VaultCrypto.seal(kek, vaultKey, aad)
        } finally {
            VaultCrypto.wipe(kek)
        }
    }

    private fun unwrapVault(prefs: Preferences, passphrase: CharArray): ByteArray? {
        val salt = unb64(prefs[KEY_SALT]) ?: return null
        val storedIterations = prefs[KEY_ITERATIONS] ?: return null
        val wrapped = prefs[KEY_WRAPPED_KEY] ?: return null
        return unwrap(salt, storedIterations, wrapped, passphrase, AAD_VAULT_BYTES)
    }

    private fun unwrapRecovery(prefs: Preferences, code: String): ByteArray? {
        val salt = unb64(prefs[KEY_RECOVERY_SALT]) ?: return null
        val storedIterations = prefs[KEY_RECOVERY_ITERATIONS] ?: return null
        val wrapped = prefs[KEY_WRAPPED_RECOVERY] ?: return null
        val chars = VaultCrypto.normalizeRecoveryCode(code).toCharArray()
        if (chars.isEmpty()) return null
        return try {
            unwrap(salt, storedIterations, wrapped, chars, AAD_RECOVERY_BYTES)
        } finally {
            chars.fill('\u0000')
        }
    }

    private fun unwrap(
        salt: ByteArray,
        storedIterations: Int,
        wrapped: String,
        passphrase: CharArray,
        aad: ByteArray
    ): ByteArray? {
        if (storedIterations <= 0) return null
        val kek = runCatching {
            VaultCrypto.deriveKek(passphrase, salt, storedIterations)
        }.getOrNull() ?: return null
        return try {
            VaultCrypto.open(kek, wrapped, aad)
        } finally {
            VaultCrypto.wipe(kek)
        }
    }

    private suspend fun storeBiometricWrapping(cipher: Cipher, vaultKey: ByteArray) {
        // AAD first, and only here: this runs after the prompt authenticated the operation.
        cipher.updateAAD(AAD_BIOMETRIC_BYTES)
        val wrapped = cipher.doFinal(vaultKey)
        val encodedIv = b64(cipher.iv)
        store.edit { prefs ->
            prefs[KEY_BIOMETRIC_WRAPPED] = b64(wrapped)
            prefs[KEY_BIOMETRIC_IV] = encodedIv
        }
        biometricIvB64 = encodedIv
        _state.update { it.copy(biometricEnabled = true) }
    }

    private suspend fun forgetBiometric() {
        biometricIvB64 = null
        runCatching {
            store.edit { prefs ->
                prefs.remove(KEY_BIOMETRIC_WRAPPED)
                prefs.remove(KEY_BIOMETRIC_IV)
            }
        }
        runCatching { keystore().deleteEntry(BIOMETRIC_ALIAS) }
        _state.update { it.copy(biometricEnabled = false) }
    }

    /** Non-suspending variant for [biometricCipher], which runs on the UI thread. */
    private fun forgetBiometricAsync() {
        biometricIvB64 = null
        _state.update { it.copy(biometricEnabled = false) }
        scope.launch { forgetBiometric() }
    }

    private fun keystore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun existingBiometricKey(): SecretKey? =
        (keystore().getEntry(BIOMETRIC_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey

    private fun biometricKey(): SecretKey {
        existingBiometricKey()?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                BIOMETRIC_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                // The passphrase stays the master factor; the fingerprint only unlocks this
                // convenience wrapping of the same vault key.
                .setUserAuthenticationRequired(true)
                // A newly enrolled finger revokes the key on purpose: someone who adds their own
                // fingerprint to a stolen phone must not inherit vault access.
                .setInvalidatedByBiometricEnrollment(true)
                .build()
        )
        return generator.generateKey()
    }

    private suspend fun readPrefs(): Preferences? =
        runCatching { store.data.first() }.getOrNull()

    private fun isConfigured(prefs: Preferences): Boolean =
        prefs[KEY_SALT] != null && prefs[KEY_ITERATIONS] != null && prefs[KEY_WRAPPED_KEY] != null

    private fun createdAt(prefs: Preferences): Long =
        prefs[KEY_CREATED_AT] ?: System.currentTimeMillis()

    private fun b64(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    private fun unb64(value: String?): ByteArray? =
        value?.let { runCatching { Base64.getDecoder().decode(it) }.getOrNull() }

    companion object {
        const val DEFAULT_AUTO_LOCK_MINUTES: Int = 5
        const val DEFAULT_AUTO_LOCK_SECONDS: Int = DEFAULT_AUTO_LOCK_MINUTES * 60
        const val PASSPHRASE_VALIDITY_MILLIS: Long = 72L * 60L * 60L * 1000L

        internal fun isPassphraseExpired(lastUsedAt: Long, now: Long): Boolean =
            lastUsedAt <= 0L || now < lastUsedAt || now - lastUsedAt >= PASSPHRASE_VALIDITY_MILLIS

        // One vault key is wrapped three times (passphrase, recovery code, biometric Keystore
        // key). The AAD keeps those wrappings from impersonating one another: a copy of the
        // recovery blob replayed where the passphrase blob is expected fails to open.
        const val AAD_VAULT: String = "vault"
        const val AAD_RECOVERY: String = "recovery"
        const val AAD_BIOMETRIC: String = "biometric"

        private val AAD_VAULT_BYTES = AAD_VAULT.toByteArray(Charsets.UTF_8)
        private val AAD_RECOVERY_BYTES = AAD_RECOVERY.toByteArray(Charsets.UTF_8)
        private val AAD_BIOMETRIC_BYTES = AAD_BIOMETRIC.toByteArray(Charsets.UTF_8)

        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val BIOMETRIC_ALIAS = "timetrace.vault.bio"

        private val KEY_SALT = stringPreferencesKey("salt")
        private val KEY_ITERATIONS = intPreferencesKey("iterations")
        private val KEY_WRAPPED_KEY = stringPreferencesKey("wrapped_key")
        private val KEY_RECOVERY_SALT = stringPreferencesKey("recovery_salt")
        private val KEY_RECOVERY_ITERATIONS = intPreferencesKey("recovery_iterations")
        private val KEY_WRAPPED_RECOVERY = stringPreferencesKey("wrapped_key_recovery")
        private val KEY_BIOMETRIC_WRAPPED = stringPreferencesKey("biometric_wrapped_key")
        private val KEY_BIOMETRIC_IV = stringPreferencesKey("biometric_iv")
        private val KEY_CREATED_AT = longPreferencesKey("created_at")
        private val KEY_LAST_PASSPHRASE_UNLOCK = longPreferencesKey("last_passphrase_unlock")
    }
}

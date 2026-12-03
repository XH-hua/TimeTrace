package com.timetrace.core.data.security

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * The symmetric core of the private-notes vault: PBKDF2 for the key-encryption key, AES-256-GCM
 * for every envelope.
 *
 * This file is deliberately pure JDK. The app's other Keystore helper ([SecretStore]) uses
 * `android.util.Base64`, which is an unmocked stub in JVM unit tests; this class is exercised
 * directly by `VaultCryptoTest`, so it uses `java.util.Base64` instead. That class exists since
 * API 26 (the app's minSdk) and its encoder never inserts line breaks, so it already behaves like
 * `Base64.NO_WRAP`.
 *
 * Two rules callers rely on:
 *  - [seal] is allowed to throw; a wrong-sized key or a corrupt cipher state is a programming
 *    error and must not be mistaken for "wrong passphrase".
 *  - [open] never throws. It returns null for every failure mode — missing prefix, bad Base64,
 *    truncated bundle, wrong key, altered ciphertext, mismatched AAD — because the caller has to
 *    decide between "wrong passphrase" and "this row cannot be read", and an exception thrown
 *    from a note-list mapper would take the whole screen down.
 */
object VaultCrypto {

    /** Bumped only when the on-disk envelope shape changes; [PREFIX] carries it too. */
    const val VERSION: Int = 1

    /** Production PBKDF2 work factor. Tests pass a much lower value. */
    const val ITERATIONS: Int = 200_000

    const val SALT_BYTES: Int = 16
    const val KEY_BYTES: Int = 32
    const val IV_BYTES: Int = 12
    const val TAG_BITS: Int = 128

    /** Marks this envelope format so a future version can be told apart from it. */
    const val PREFIX: String = "v1:"

    /**
     * 32 characters with I/O/0/1 removed: those are the pairs people miscopy. 24 letters plus 8
     * digits is exactly 32, so one draw from [SecureRandom] stays uniform.
     */
    const val RECOVERY_ALPHABET: String = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    const val RECOVERY_LENGTH: Int = 32
    const val RECOVERY_GROUP: Int = 4

    private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_ALGORITHM = "AES"

    private val random = SecureRandom()

    fun randomBytes(size: Int): ByteArray = ByteArray(size).also(random::nextBytes)

    /**
     * Derives the 32-byte key-encryption key from a passphrase.
     *
     * [PBEKeySpec] copies the chars into its own buffer; `clearPassword()` is what drops that
     * copy. The caller's array is deliberately left untouched — the unlock screen may reuse it,
     * and wiping it here would turn a retry into a silent mismatch.
     */
    fun deriveKek(passphrase: CharArray, salt: ByteArray, iterations: Int = ITERATIONS): ByteArray {
        val spec = PBEKeySpec(passphrase, salt, iterations, KEY_BYTES * 8)
        try {
            return SecretKeyFactory.getInstance(KDF_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    /**
     * Seals [plain] under [key]. Layout: `v1:` + Base64(iv | ciphertext + GCM tag).
     *
     * The AAD is the caller's anti-substitution tag: note rows pass the note id, the vault passes
     * one of [VaultRepository.AAD_VAULT] / [VaultRepository.AAD_RECOVERY] /
     * [VaultRepository.AAD_BIOMETRIC]. Two envelopes sealed under the same key but different AAD
     * cannot be swapped for each other.
     */
    fun seal(key: ByteArray, plain: ByteArray, aad: ByteArray): String {
        val iv = randomBytes(IV_BYTES)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(key, KEY_ALGORITHM),
            GCMParameterSpec(TAG_BITS, iv)
        )
        cipher.updateAAD(aad)
        val body = cipher.doFinal(plain)
        val packed = ByteArray(iv.size + body.size)
        System.arraycopy(iv, 0, packed, 0, iv.size)
        System.arraycopy(body, 0, packed, iv.size, body.size)
        return PREFIX + Base64.getEncoder().encodeToString(packed)
    }

    /** Opens a [seal] envelope, or null when anything about it is wrong. Never throws. */
    fun open(key: ByteArray, sealed: String, aad: ByteArray): ByteArray? {
        if (!sealed.startsWith(PREFIX)) return null
        val packed = runCatching {
            Base64.getDecoder().decode(sealed.substring(PREFIX.length))
        }.getOrNull() ?: return null
        // Must be longer than the IV; a bare IV has no tag and GCM would reject it anyway.
        if (packed.size <= IV_BYTES) return null
        return runCatching {
            val iv = packed.copyOfRange(0, IV_BYTES)
            val body = packed.copyOfRange(IV_BYTES, packed.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(key, KEY_ALGORITHM),
                GCMParameterSpec(TAG_BITS, iv)
            )
            cipher.updateAAD(aad)
            cipher.doFinal(body)
        }.getOrNull()
    }

    fun sealText(key: ByteArray, text: String, aad: ByteArray): String =
        seal(key, text.toByteArray(Charsets.UTF_8), aad)

    fun openText(key: ByteArray, sealed: String, aad: ByteArray): String? =
        open(key, sealed, aad)?.toString(Charsets.UTF_8)

    /**
     * Best-effort zero fill. The JVM offers no guarantee that our copy is the only one, but
     * dropping the bytes we hold shortens the window when the process is later dumped.
     */
    fun wipe(bytes: ByteArray?) {
        bytes?.fill(0)
    }

    /**
     * A 32-character recovery code grouped as `ABCD-EFGH-…`.
     *
     * The code *is* the passphrase for the recovery wrapping: callers normalize it and feed its
     * UTF-8 bytes to [deriveKek] with a salt of its own.
     */
    fun generateRecoveryCode(): String {
        val chars = CharArray(RECOVERY_LENGTH) {
            RECOVERY_ALPHABET[random.nextInt(RECOVERY_ALPHABET.length)]
        }
        return buildString {
            chars.forEachIndexed { index, c ->
                if (index > 0 && index % RECOVERY_GROUP == 0) append('-')
                append(c)
            }
        }
    }

    /**
     * Case-, space- and dash-insensitive form of a recovery code. Only ASCII letters and digits
     * survive, so copy-paste artifacts (non-breaking spaces, zero-width characters, a stray
     * Chinese full stop) cannot silently change the derived key. `uppercase()` is locale-free.
     */
    fun normalizeRecoveryCode(code: String): String =
        code.filter { it in '0'..'9' || it in 'a'..'z' || it in 'A'..'Z' }.uppercase()
}

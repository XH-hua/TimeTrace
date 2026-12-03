package com.timetrace.feature.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.repository.PrivateNoteRepository
import com.timetrace.core.data.security.VaultRepository
import com.timetrace.core.data.security.VaultState
import com.timetrace.core.data.security.VaultStatus
import javax.crypto.Cipher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The 备忘 / 回收站 switch at the top of the privacy page. */
enum class PrivacyFilter { NOTES, TRASH }

/**
 * State for the privacy page: the vault state machine, the private list (or the trash), and
 * the one-shot recovery code the setup/reset paths hand back.
 *
 * Why the vault state is forwarded verbatim instead of being copied into a local status: locking
 * and unlocking happen in the repository (a fingerprint prompt or the app shell's auto-lock can
 * fire while this screen is not even visible), and a second local copy would be the thing that
 * goes stale and leaves ciphertext on screen. Every list flow is gated on [VaultStatus.Unlocked]
 * here, so a lock empties the list in the same frame the status changes — the repository's Room
 * flows would not emit on lock, because locking does not touch the database.
 */
class PrivacyViewModel(
    private val vault: VaultRepository,
    private val privateNotes: PrivateNoteRepository
) : ViewModel() {

    val vaultState: StateFlow<VaultState> = vault.state

    private val _filter = MutableStateFlow(PrivacyFilter.NOTES)
    val filter: StateFlow<PrivacyFilter> = _filter.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /**
     * True while a PBKDF2 call (setup/unlock/reset) is in flight. The screen uses it to disable
     * the buttons and show a spinner instead of accepting a second tap that would start a second
     * 200k-iteration derivation.
     */
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** Non-null only between a successful setup/reset and the user acknowledging the dialog. */
    private val _recoveryCode = MutableStateFlow<String?>(null)
    val recoveryCode: StateFlow<String?> = _recoveryCode.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    /**
     * What the list shows. combine + flatMapLatest rather than a manual re-subscribe: the
     * repository's search() and observeNotes() are different flows, and the vault state is a
     * third dimension — an empty list while locked, a live flow while unlocked.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val notes: StateFlow<List<Note>> =
        combine(_filter, _query, vault.state) { filter, query, state ->
            ListRequest(filter, query.trim(), state.status)
        }.flatMapLatest { request ->
            if (request.status != VaultStatus.Unlocked) {
                flowOf(emptyList())
            } else when (request.filter) {
                PrivacyFilter.TRASH -> privateNotes.observeTrash()
                PrivacyFilter.NOTES ->
                    if (request.query.isEmpty()) privateNotes.observeNotes()
                    else privateNotes.search(request.query)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private data class ListRequest(
        val filter: PrivacyFilter,
        val query: String,
        val status: VaultStatus
    )

    fun setFilter(filter: PrivacyFilter) {
        _filter.value = filter
    }

    fun onQueryChange(query: String) {
        _query.value = query
    }

    /** Records activity for the app shell's auto-lock; safe to call at any time. */
    fun touch() = vault.touch()

    // ---- setup / unlock / lock --------------------------------------------------------

    /**
     * First-run setup. The recovery code is held here rather than returned to the caller so the
     * dialog survives the recomposition that follows the status change to Unlocked.
     */
    fun setup(passphrase: String) = viewModelScope.launch {
        _busy.value = true
        val code = try {
            vault.setup(passphrase.toCharArray())
        } finally {
            _busy.value = false
        }
        if (code == null) {
            // setup() refuses to overwrite an existing vault; that is not a failure the user
            // should retry, it means the page was rendered a beat before the first DataStore
            // read settled and the vault does exist after all.
            val alreadyConfigured = vault.state.value.status != VaultStatus.NotConfigured
            _messages.tryEmit(
                if (alreadyConfigured) "已经设置过隐私口令，请直接用口令解锁" else "创建失败，请重试"
            )
        } else {
            _recoveryCode.value = code
        }
    }

    fun unlock(passphrase: String) = viewModelScope.launch {
        _busy.value = true
        val ok = try {
            vault.unlock(passphrase.toCharArray())
        } finally {
            _busy.value = false
        }
        if (!ok) _messages.tryEmit("口令不对")
    }

    /** Recovery-code path: resets the passphrase and issues a fresh recovery code in one step. */
    fun unlockWithRecovery(code: String, newPassphrase: String, onSuccess: () -> Unit) =
        viewModelScope.launch {
            _busy.value = true
            val newCode = try {
                vault.resetWithRecoveryCode(code, newPassphrase.toCharArray())
            } finally {
                _busy.value = false
            }
            if (newCode == null) {
                _messages.tryEmit("恢复码无效，或新口令不符合要求")
            } else {
                _recoveryCode.value = newCode
                _messages.tryEmit("口令已重置，请抄下新的恢复码")
                onSuccess()
            }
        }

    fun lock() = vault.lock()

    fun dismissRecoveryCode() {
        _recoveryCode.value = null
    }

    // ---- list actions -----------------------------------------------------------------

    fun create(onCreated: (String) -> Unit) = viewModelScope.launch {
        val id = privateNotes.create()
        if (id == null) _messages.tryEmit("隐私已上锁，无法新建") else onCreated(id)
    }

    fun moveToTrash(id: String) = viewModelScope.launch {
        privateNotes.moveToTrash(id)
        _messages.tryEmit("已移到回收站")
    }

    fun restore(id: String) = viewModelScope.launch {
        privateNotes.restore(id)
        _messages.tryEmit("已恢复")
    }

    fun deleteForever(id: String) = viewModelScope.launch {
        privateNotes.deleteForever(id)
        _messages.tryEmit("已永久删除")
    }

    // ---- biometric --------------------------------------------------------------------

    /** Called with the cipher a successful enrollment prompt authenticated. */
    fun completeBiometricEnrollment(cipher: Cipher) = viewModelScope.launch {
        if (vault.completeBiometricEnrollment(cipher)) {
            _messages.tryEmit("已开启指纹解锁")
        } else {
            _messages.tryEmit("指纹开启失败，请重试")
        }
    }

    fun disableBiometric() = viewModelScope.launch {
        vault.disableBiometric()
        _messages.tryEmit("已关闭指纹解锁")
    }

    fun unlockWithBiometric(cipher: Cipher) = viewModelScope.launch {
        _busy.value = true
        val ok = try {
            vault.unlockWithBiometric(cipher)
        } finally {
            _busy.value = false
        }
        if (!ok) _messages.tryEmit("指纹解锁失败，请用口令解锁")
    }
}

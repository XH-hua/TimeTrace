package com.timetrace.feature.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.backup.PrivatePlainBackup
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteSort
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.PrivateNoteRepository
import com.timetrace.core.data.security.VaultRepository
import com.timetrace.core.data.security.VaultState
import com.timetrace.core.data.security.VaultStatus
import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.data.settings.NoteLayout
import com.timetrace.core.data.settings.NoteListTime
import com.timetrace.core.data.settings.SettingsRepository
import javax.crypto.Cipher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
 *
 * The list is presented exactly like 备忘录: [layout], [sort] and [listTime] are the same
 * settings the public list reads (设置 · 样式), and the sorting happens in memory because the
 * private repository has one DAO query per read model, not one per sort order.
 */
class PrivacyViewModel(
    private val vault: VaultRepository,
    private val privateNotes: PrivateNoteRepository,
    private val settingsRepository: SettingsRepository,
    private val folderRepository: FolderRepository
) : ViewModel() {

    val vaultState: StateFlow<VaultState> = vault.state

    private val preferences: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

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

    /** Same three presentation settings the public list reads under 设置 · 样式. */
    val layout: StateFlow<NoteLayout> = preferences
        .map { it.noteLayout }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, NoteLayout.WATERFALL)

    val sort: StateFlow<NoteSort> = preferences
        .map { it.noteSort }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, NoteSort.UPDATED_DESC)

    /** 设置 · 列表显示时间 — which timestamp a card prints. */
    val listTime: StateFlow<NoteListTime> = preferences
        .map { it.noteListTime }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, NoteListTime.UPDATED)

    /** Folders are plaintext metadata, so they are readable even while the vault is locked. */
    val folders: StateFlow<List<Folder>> = folderRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Folder names by id, for the badge a card shows under 全部. */
    val folderNames: StateFlow<Map<String, String>> = folders
        .map { list -> list.associate { it.id to it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /**
     * What the list shows. combine + flatMapLatest rather than a manual re-subscribe: the
     * repository's search() and observeNotes() are different flows, and the vault state is a
     * third dimension — an empty list while locked, a live flow while unlocked.
     *
     * The trash keeps the repository's own 删除于 ordering; only the notes view is re-sorted,
     * because a card's badge and timestamp there follow 设置 · 样式.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val notes: StateFlow<List<Note>> =
        combine(
            _filter,
            _query,
            vault.state,
            preferences.map { it.noteSort }.distinctUntilChanged()
        ) { filter, query, state, sort ->
            ListRequest(filter, query.trim(), state.status, sort)
        }.flatMapLatest { request ->
            if (request.status != VaultStatus.Unlocked) {
                flowOf(emptyList())
            } else when (request.filter) {
                PrivacyFilter.TRASH -> privateNotes.observeTrash()
                PrivacyFilter.NOTES ->
                    source(request.query).map { list -> sortedForDisplay(list, request.sort) }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The read model behind the notes view: everything, or the pinyin-aware search result. */
    private fun source(query: String): Flow<List<Note>> =
        if (query.isEmpty()) privateNotes.observeNotes() else privateNotes.search(query)

    /**
     * 备忘录 sorts in SQL (`ORDER BY isPinned DESC, …`), but the private repository exposes one
     * query per read model. Re-applying the same ordering in memory keeps the two lists in the
     * same order: pinned first, then the chosen [sort]. A stable sort, so ties keep DAO order.
     */
    private fun sortedForDisplay(notes: List<Note>, sort: NoteSort): List<Note> {
        val order: Comparator<Note> = when (sort) {
            NoteSort.UPDATED_DESC -> compareByDescending<Note> { it.updatedAt }
            NoteSort.CREATED_DESC -> compareByDescending<Note> { it.createdAt }
            // displayTitle, case-insensitive — the same key the SQL list sorts by
            // (`title COLLATE NOCASE`), with the fallback title kept in step.
            NoteSort.TITLE_ASC -> Comparator<Note> { a, b ->
                a.displayTitle.compareTo(b.displayTitle, ignoreCase = true)
            }
        }
        return notes.sortedWith(compareByDescending<Note> { it.isPinned }.then(order))
    }

    private data class ListRequest(
        val filter: PrivacyFilter,
        val query: String,
        val status: VaultStatus,
        val sort: NoteSort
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

    // ---- plaintext export ------------------------------------------------------------

    /**
     * 导出明文副本 asks for the passphrase again even though the page is already
     * unlocked: the file leaves the app, so the export itself deserves a fresh proof that
     * the person holding the phone is the vault's owner.
     *
     * [VaultRepository.unlock] unwraps the same vault key the session already holds, so
     * this is a pure re-authentication — it does not rotate or change anything.
     */
    fun verifyPassphraseForExport(passphrase: String, onResult: (Boolean) -> Unit) =
        viewModelScope.launch {
            _busy.value = true
            val ok = try {
                vault.unlock(passphrase.toCharArray())
            } finally {
                _busy.value = false
            }
            onResult(ok)
        }

    /**
     * The recovery-code path verifies with [VaultRepository.unlockWithRecoveryCode], the
     * non-destructive one: 重置口令 is a separate operation and must not happen just
     * because someone chose to prove identity with the code.
     */
    fun verifyRecoveryForExport(code: String, onResult: (Boolean) -> Unit) =
        viewModelScope.launch {
            _busy.value = true
            val ok = try {
                vault.unlockWithRecoveryCode(code)
            } finally {
                _busy.value = false
            }
            onResult(ok)
        }

    fun verifyBiometricForExport(cipher: Cipher, onResult: (Boolean) -> Unit) =
        viewModelScope.launch {
            _busy.value = true
            val ok = try {
                vault.unlockWithBiometric(cipher)
            } finally {
                _busy.value = false
            }
            onResult(ok)
        }

    /**
     * Builds the plaintext document for 导出明文副本. Null means either "no private memo
     * to export" or "the vault locked while the picker was open"; the caller checks the
     * status to word the failure.
     */
    suspend fun buildPlainExport(appVersion: String): String? {
        if (vault.state.value.status != VaultStatus.Unlocked) return null
        val all = privateNotes.observeNotes().first()
        if (all.isEmpty()) return null
        return PrivatePlainBackup.encode(
            notes = all,
            folderNames = folderNames.value,
            appVersion = appVersion
        )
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

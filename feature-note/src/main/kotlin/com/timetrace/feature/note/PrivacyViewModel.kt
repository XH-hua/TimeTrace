package com.timetrace.feature.note

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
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

    // Keep the grid's lane assignments across navigation, not just the scroll position.
    val waterfallState = LazyStaggeredGridState()
    val listState = LazyListState()
    val compactState = LazyListState()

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

    /** Keep card presentation consistent with the public list across editor visits. */
    val firstLineAsTitle: StateFlow<Boolean> = preferences
        .map { it.firstLineAsTitle }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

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
        combine(_filter, vault.state) { filter, state -> filter to state.status }
            .flatMapLatest { (filter, status) ->
                if (status != VaultStatus.Unlocked) {
                flowOf(emptyList())
                } else when (filter) {
                    // Only switching the outer filter needs an eager clear. Query and sort
                    // changes stay inside the notes branch, so typing does not flash an empty
                    // state between Room emissions.
                    PrivacyFilter.TRASH -> privateNotes.observeTrash().clearOnSubscription()
                    PrivacyFilter.NOTES -> combine(
                        _query,
                        preferences.map { it.noteSort }.distinctUntilChanged()
                    ) { query, sort ->
                        NoteQuery(query.trim(), sort)
                    }.distinctUntilChanged().flatMapLatest { request ->
                        source(request.query).map { list -> sortedForDisplay(list, request.sort) }
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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

    private data class NoteQuery(
        val query: String,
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

    private fun applyToNotes(ids: Set<String>, message: String, action: suspend (String) -> Unit) =
        viewModelScope.launch {
            for (id in ids) {
                if (vaultState.value.status != VaultStatus.Unlocked) return@launch
                action(id)
            }
            _messages.tryEmit(message)
        }

    fun setPinned(ids: Set<String>, pinned: Boolean) =
        applyToNotes(ids, if (pinned) "已置顶" else "已取消置顶") { privateNotes.setPinned(it, pinned) }

    fun moveToFolder(ids: Set<String>, folderId: String?) =
        applyToNotes(ids, "已移动") { privateNotes.setFolder(it, folderId) }

    fun moveToTrash(id: String) = moveToTrash(setOf(id))
    fun moveToTrash(ids: Set<String>) = applyToNotes(ids, "已移到回收站", privateNotes::moveToTrash)

    fun restore(id: String) = restore(setOf(id))
    fun restore(ids: Set<String>) = applyToNotes(ids, "已恢复", privateNotes::restore)

    fun deleteForever(id: String) = deleteForever(setOf(id))
    fun deleteForever(ids: Set<String>) = applyToNotes(ids, "已永久删除", privateNotes::deleteForever)

    fun emptyTrash() = viewModelScope.launch {
        if (vaultState.value.status != VaultStatus.Unlocked) return@launch
        privateNotes.emptyTrash()
        _messages.tryEmit("隐私回收站已清空")
    }

    fun makePublic(id: String) = viewModelScope.launch {
        _messages.tryEmit(if (privateNotes.makePublic(id)) "已取消私密" else "取消私密失败")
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

/**
 * flatMapLatest keeps the last value while a newly selected source is still loading. The
 * recycle bin and the active-note list are mutually exclusive views, so retaining one across
 * that handoff briefly paints deleted rows in the wrong tab. Emitting an empty list on every
 * subscription closes that window before Room supplies the first row of the new query.
 */
internal fun <T> Flow<List<T>>.clearOnSubscription(): Flow<List<T>> =
    onStart { emit(emptyList()) }

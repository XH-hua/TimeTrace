package com.timetrace.feature.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteColor
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.PrivateNoteRepository
import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.data.settings.SettingsRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Editor state for one private memo.
 *
 * The editor now looks and behaves like [NoteEditorViewModel]'s page — the same 600 ms
 * autosave, the same colour / pin / archive / folder controls — while keeping the two
 * differences that come from operating on ciphertext:
 *
 *  - loading can legitimately fail. A locked vault makes [PrivateNoteRepository.getNote]
 *    return null, and the screen must say "this memo cannot be opened" instead of pretending
 *    it is empty and letting the user type over it;
 *  - a save can fail *after* typing started. When the vault locks mid-edit the write is
 *    refused, and [locked] freezes the fields so the visible text is not silently discarded
 *    while the user keeps typing.
 *
 * Every mutation (text, colour, pin, archive, folder) goes through the same
 * [PrivateNoteRepository.save] path; the split between the debounced text write and the
 * immediate metadata write only decides *when* the row is written, never *what* it holds:
 * each write snapshots the current editor state, so a pending text debounce cannot be undone
 * by a colour tap and vice versa.
 */
@OptIn(FlowPreview::class)
class PrivateEditorViewModel(
    private val privateNotes: PrivateNoteRepository,
    folderRepository: FolderRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    enum class LoadState { LOADING, READY, UNAVAILABLE }

    enum class SaveState { IDLE, SAVING, SAVED }

    private val _title = MutableStateFlow("")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _content = MutableStateFlow("")
    val content: StateFlow<String> = _content.asStateFlow()

    private val _isPinned = MutableStateFlow(false)
    val isPinned: StateFlow<Boolean> = _isPinned.asStateFlow()

    private val _isArchived = MutableStateFlow(false)
    val isArchived: StateFlow<Boolean> = _isArchived.asStateFlow()

    private val _color = MutableStateFlow(NoteColor.NONE)
    val color: StateFlow<NoteColor> = _color.asStateFlow()

    private val _folderId = MutableStateFlow<String?>(null)
    val folderId: StateFlow<String?> = _folderId.asStateFlow()

    // Surfaced under the title when 设置 · 便签日期 asks for them.
    private val _createdAt = MutableStateFlow(System.currentTimeMillis())
    val createdAt: StateFlow<Long> = _createdAt.asStateFlow()

    private val _updatedAt = MutableStateFlow(System.currentTimeMillis())
    val updatedAt: StateFlow<Long> = _updatedAt.asStateFlow()

    private val _folders = MutableStateFlow<List<Folder>>(emptyList())
    val folders: StateFlow<List<Folder>> = _folders.asStateFlow()

    /** 编辑页显示颜色标记 / 便签日期; read-only preferences, mirrored from DataStore. */
    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _loadState = MutableStateFlow(LoadState.LOADING)
    val loadState: StateFlow<LoadState> = _loadState.asStateFlow()

    private val _saveState = MutableStateFlow(SaveState.IDLE)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    /** Set when a write was refused because the vault locked; also disables the fields. */
    private val _locked = MutableStateFlow(false)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    /** The row as loaded, used as the base for every save so metadata is not invented here. */
    private var note: Note? = null
    private var baseline = Draft("", "")
    private var loading = false

    /**
     * Serialises the debounced write and the immediate metadata writes. Two overlapping saves
     * would be harmless in content (both snapshot the CURRENT state) but could report the
     * wrong 保存中/已自动保存 pair, so they are simply not allowed to overlap.
     */
    private val saveMutex = Mutex()

    init {
        viewModelScope.launch {
            folderRepository.observeAll().collect { _folders.value = it }
        }

        // Same 600 ms settle the public editor uses; the baseline keeps the load itself from
        // counting as an edit (combine() emits as soon as the fields are populated).
        viewModelScope.launch {
            combine(_title, _content) { title, content -> Draft(title, content) }
                .distinctUntilChanged()
                .debounce(600)
                .collect { draft ->
                    if (_loadState.value == LoadState.READY &&
                        !_locked.value &&
                        draft != baseline
                    ) {
                        persistAll()
                    }
                }
        }
    }

    /**
     * Loads the memo once. Called from `LaunchedEffect(noteId)`; replaying it is harmless
     * because [loading] and the READY state make the second call a no-op.
     */
    fun load(noteId: String) {
        if (loading || _loadState.value != LoadState.LOADING) return
        loading = true
        viewModelScope.launch {
            val loaded = privateNotes.getNote(noteId)
            if (loaded == null) {
                _loadState.value = LoadState.UNAVAILABLE
            } else {
                note = loaded
                // Baseline before the fields: the debounce then compares against exactly what
                // was loaded and writes nothing until the user actually edits.
                baseline = Draft(loaded.title, loaded.content)
                _title.value = loaded.title
                _content.value = loaded.content
                _isPinned.value = loaded.isPinned
                _isArchived.value = loaded.isArchived
                _color.value = loaded.color
                _folderId.value = loaded.folderId
                _createdAt.value = loaded.createdAt
                _updatedAt.value = loaded.updatedAt
                _loadState.value = LoadState.READY
            }
            loading = false
        }
    }

    fun onTitleChange(value: String) {
        _title.value = value
    }

    fun onContentChange(value: String) {
        _content.value = value
    }

    /** 置顶 — an immediate write so closing the editor right after the tap keeps it. */
    fun togglePin() {
        if (!canEdit()) return
        _isPinned.value = !_isPinned.value
        saveNow()
    }

    fun setColor(color: NoteColor) {
        if (!canEdit()) return
        _color.value = color
        saveNow()
    }

    fun setArchived(archived: Boolean) {
        if (!canEdit()) return
        _isArchived.value = archived
        saveNow()
    }

    /** Moves this memo into a folder, or to 未分类 when [folderId] is null. */
    fun setFolder(folderId: String?) {
        if (!canEdit()) return
        _folderId.value = folderId
        saveNow()
    }

    /**
     * Deletes via the trash (soft delete) so the memo remains recoverable while private.
     *
     * [onDone] runs after the write, not before: the editor is a nav destination, so popping
     * it cancels this ViewModel's scope — navigating in the same frame as the launch could
     * cancel the delete before Room ever sees it.
     */
    fun moveToTrash(onDone: () -> Unit = {}) = viewModelScope.launch {
        val id = note?.id
        if (id != null) privateNotes.moveToTrash(id)
        onDone()
    }

    /**
     * 取消私密: decrypts the row back to plaintext and reports whether it worked. The caller
     * navigates back only on success — a locked vault must leave the editor where it is.
     */
    fun makePublic(onResult: (Boolean) -> Unit) = viewModelScope.launch {
        val id = note?.id ?: return@launch onResult(false)
        val ok = privateNotes.makePublic(id)
        if (!ok) _messages.tryEmit("隐私已上锁，无法取消私密")
        onResult(ok)
    }

    private fun canEdit(): Boolean = _loadState.value == LoadState.READY && !_locked.value

    private fun saveNow() {
        viewModelScope.launch { persistAll() }
    }

    /**
     * Writes one snapshot of the whole editor. Everything the page can change is included, so
     * the debounced text save and an immediate colour/pin/folder tap can never clobber each
     * other's fields.
     */
    private suspend fun persistAll() {
        if (!canEdit()) return
        val current = note ?: return
        saveMutex.withLock {
            // Re-check inside the lock: the vault may have locked while this call queued.
            if (_locked.value) return
            _saveState.value = SaveState.SAVING
            val snapshot = current.copy(
                title = _title.value,
                content = _content.value,
                isPinned = _isPinned.value,
                isArchived = _isArchived.value,
                color = _color.value,
                folderId = _folderId.value
            )
            val saved = privateNotes.save(snapshot)
            if (!saved) {
                // The vault locked between two keystrokes. Stop autosaving and freeze the
                // editor: re-encrypting with no session key is impossible, so the only honest
                // state is "your change is not on disk".
                _locked.value = true
                _saveState.value = SaveState.IDLE
                _messages.tryEmit("隐私已上锁，改动没有保存")
                return
            }
            val now = System.currentTimeMillis()
            note = snapshot.copy(updatedAt = now)
            baseline = Draft(snapshot.title, snapshot.content)
            _updatedAt.value = now
            _saveState.value = SaveState.SAVED
        }
    }

    private data class Draft(val title: String, val content: String)
}

package com.timetrace.feature.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteColor
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.PrivateNoteRepository
import com.timetrace.core.data.util.Ids
import kotlinx.coroutines.Job
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Private editor drafts live in memory. Only the repository prepares encrypted writes. */
@OptIn(FlowPreview::class)
internal class PrivateEditorViewModel(
    unlocked: Flow<Boolean>,
    folderList: Flow<List<Folder>>,
    private val fetch: suspend (String) -> Note?,
    private val prepare: (Note) -> (suspend () -> Unit)?,
    private val trash: suspend (String) -> Unit,
    private val publish: suspend (String) -> Boolean
) : ViewModel(), EditorModel {
    constructor(notes: PrivateNoteRepository, folders: FolderRepository) : this(
        notes.unlocked, folders.observeAll(), notes::getNote, notes::prepareSave,
        notes::moveToTrash, notes::makePublic
    )

    enum class LoadState { LOADING, READY, UNAVAILABLE }


    private val _title = MutableStateFlow("")
    override val title: StateFlow<String> = _title.asStateFlow()

    private val _content = MutableStateFlow("")
    override val content: StateFlow<String> = _content.asStateFlow()

    private val _isPinned = MutableStateFlow(false)
    override val isPinned: StateFlow<Boolean> = _isPinned.asStateFlow()

    private val _isArchived = MutableStateFlow(false)
    override val isArchived: StateFlow<Boolean> = _isArchived.asStateFlow()

    private val _color = MutableStateFlow(NoteColor.NONE)
    override val color: StateFlow<NoteColor> = _color.asStateFlow()

    private val _folderId = MutableStateFlow<String?>(null)
    override val folderId: StateFlow<String?> = _folderId.asStateFlow()

    // Surfaced under the title when 设置 · 便签日期 asks for them.
    private val _createdAt = MutableStateFlow(System.currentTimeMillis())
    override val createdAt: StateFlow<Long> = _createdAt.asStateFlow()

    private val _updatedAt = MutableStateFlow(System.currentTimeMillis())
    override val updatedAt: StateFlow<Long> = _updatedAt.asStateFlow()

    private val _folders = MutableStateFlow<List<Folder>>(emptyList())
    override val folders: StateFlow<List<Folder>> = _folders.asStateFlow()

    private val _loadState = MutableStateFlow(LoadState.LOADING)
    val loadState: StateFlow<LoadState> = _loadState.asStateFlow()

    private val _saveState = MutableStateFlow(SaveState.IDLE)
    override val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    /** Set when a write was refused because the vault locked; also disables the fields. */
    private val _locked = MutableStateFlow(false)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    /** The row as loaded, used as the base for every save so metadata is not invented here. */
    private var note: Note? = null
    // Only revisions, never a plaintext draft, may wait in the debounce or write queue.
    private val revision = MutableStateFlow(0L)
    private var persistedRevision = 0L
    private var loading = false
    private var hasStoredNote = false
    private var clearSaveFeedback: Job? = null

    /**
     * Serialises the debounced write and the immediate metadata writes. Two overlapping saves
     * would be harmless in content (both snapshot the CURRENT state) but could report the
     * wrong 保存中/已自动保存 pair, so they are simply not allowed to overlap.
     */
    private val saveMutex = Mutex()

    private fun clearLockedDraft() {
        _locked.value = true
        _title.value = ""
        _content.value = ""
        note = null
        _folderId.value = null
        _color.value = NoteColor.NONE
        _isPinned.value = false
        _isArchived.value = false
    }

    init {
        viewModelScope.launch {
            unlocked.collect { if (!it) clearLockedDraft() }
        }
        viewModelScope.launch {
            folderList.collect { _folders.value = it }
        }

        viewModelScope.launch {
            revision.debounce(600).collect { if (canEdit() && it != persistedRevision) persistAll() }
        }
    }

    /**
     * Loads the memo once. Called from `LaunchedEffect(noteId)`; replaying it is harmless
     * because [loading] and the READY state make the second call a no-op.
     */
    fun load(noteId: String?) {
        if (loading || _loadState.value != LoadState.LOADING) return
        if (noteId.isNullOrBlank()) {
            if (_locked.value) {
                _loadState.value = LoadState.UNAVAILABLE
                return
            }
            val now = System.currentTimeMillis()
            note = Note(id = Ids.newId(), title = "", content = "", createdAt = now, updatedAt = now, isPrivate = true)
            hasStoredNote = false
            _createdAt.value = now
            _updatedAt.value = now
            _loadState.value = LoadState.READY
            return
        }
        loading = true
        viewModelScope.launch {
            val loaded = fetch(noteId)
            if (_locked.value || loaded == null) {
                _loadState.value = LoadState.UNAVAILABLE
            } else {
                hasStoredNote = true
                note = loaded.copy(title = "", content = "", tags = emptyList())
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

    override fun onTitleChange(value: String) {
        if (canEdit() && value != _title.value) {
            _title.value = value
            revision.value++
        }
    }

    override fun onContentChange(value: String) {
        if (canEdit() && value != _content.value) {
            _content.value = value
            revision.value++
        }
    }

    /** 置顶 — an immediate write so closing the editor right after the tap keeps it. */
    override fun togglePin() {
        if (!canEdit()) return
        _isPinned.value = !_isPinned.value
        saveNow()
    }

    override fun setColor(color: NoteColor) {
        if (!canEdit()) return
        _color.value = color
        saveNow()
    }

    override fun setArchived(archived: Boolean) {
        if (!canEdit()) return
        _isArchived.value = archived
        saveNow()
    }

    /** Moves this memo into a folder, or to 未分类 when [folderId] is null. */
    override fun setFolder(folderId: String?) {
        if (!canEdit()) return
        _folderId.value = folderId
        saveNow()
    }

    private var closed = false

    // A first write in flight can still commit, so subsequent edits must queue behind it.
    private fun emptyDraft() = !hasStoredNote && !saveMutex.isLocked &&
        _title.value.isBlank() && _content.value.isBlank()

    override fun delete(onDeleted: () -> Unit) = finish({ trash(it); true }, onDeleted, deleting = true)

    fun makePublic(onDone: () -> Unit) = finish(publish, onDone)

    private fun finish(
        action: suspend (String) -> Boolean,
        onDone: () -> Unit,
        deleting: Boolean = false
    ) = viewModelScope.launch {
        if (!canEdit()) return@launch
        if (emptyDraft()) {
            if (deleting) {
                closed = true
                onDone()
            } else {
                _messages.tryEmit("请先输入内容")
            }
            return@launch
        }
        if (!persistAll() || !canEdit()) return@launch
        closed = true
        try {
            if (saveMutex.withLock { action(checkNotNull(note).id) }) onDone()
            else {
                closed = false
                _messages.tryEmit("隐私已上锁，无法完成操作")
            }
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (_: Exception) {
            closed = false
            _messages.tryEmit("操作失败，请重试")
        }
    }

    private fun canEdit() = !closed && _loadState.value == LoadState.READY && !_locked.value

    override fun flush(onSaved: () -> Unit) = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
        if (persistAll()) onSaved()
    }

    /** Called synchronously by the Activity observer before VaultAutoLock clears the key. */
    fun onStop() {
        if (canEdit()) flush()
        clearLockedDraft()
    }

    private fun saveNow() {
        revision.value++
        flush()
    }

    private fun prepareCurrent(): (suspend () -> Unit)? {
        val current = note ?: return null
        return prepare(current.copy(
            title = _title.value, content = _content.value,
            isPinned = _isPinned.value, isArchived = _isArchived.value,
            color = _color.value, folderId = _folderId.value
        ))
    }

    private suspend fun persistAll(): Boolean {
        if (!canEdit()) return false
        val requested = revision.value
        if (emptyDraft()) {
            persistedRevision = requested
            return true
        }
        if (requested == persistedRevision && !saveMutex.isLocked) return true
        return try {
            val write = prepareCurrent() ?: run {
                clearLockedDraft()
                return false
            }
            // Once sealed, let a pending stop write finish even if the screen is disposed.
            withContext(NonCancellable) {
                saveMutex.withLock {
                    if (closed) return@withLock false
                    if (requested <= persistedRevision) return@withLock true
                    coroutineScope {
                        clearSaveFeedback?.cancel()
                        _saveState.value = SaveState.IDLE
                        var slow = false
                        val feedback = launch {
                            delay(1_000)
                            slow = true
                            _saveState.value = SaveState.SAVING
                        }
                        try {
                            write()
                            hasStoredNote = true
                        } finally {
                            feedback.cancel()
                        }
                        if (slow) {
                            _saveState.value = SaveState.SAVED
                            clearSaveFeedback = viewModelScope.launch {
                                delay(1_300)
                                if (_saveState.value == SaveState.SAVED) _saveState.value = SaveState.IDLE
                            }
                        }
                    }
                    persistedRevision = requested
                    if (!_locked.value) _updatedAt.value = System.currentTimeMillis()
                    true
                }
            }
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (_: Exception) {
            _saveState.value = SaveState.FAILED
            false
        }
    }
}

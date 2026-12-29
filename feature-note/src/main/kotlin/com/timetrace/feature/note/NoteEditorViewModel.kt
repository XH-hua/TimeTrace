package com.timetrace.feature.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteColor
import com.timetrace.core.data.model.Tag
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.repository.TagRepository
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.util.Ids
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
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

@OptIn(FlowPreview::class)
internal class NoteEditorViewModel(
    private val noteRepository: NoteRepository,
    private val todoRepository: TodoRepository,
    private val tagRepository: TagRepository,
    folderRepository: FolderRepository,
    noteId: String?,
    /**
     * Folder a brand-new memo should be filed under. The memo list passes the folder
     * chip that was selected when 「+」was tapped, so "I am looking at 工作 → new memo"
     * no longer drops the memo into 未分类. Ignored for an existing memo: its home is
     * read from the database.
     */
    initialFolderId: String? = null
) : ViewModel(), EditorModel {

    /**
     * A brand new memo gets an id straight away but is only written to the database on
     * the first non-empty autosave, so leaving the editor without typing leaves no junk.
     */
    private val id: String = noteId ?: Ids.newId()
    override val preferenceId = noteId
    private val isNew: Boolean = noteId == null

    private val _title = MutableStateFlow("")
    private val _content = MutableStateFlow("")
    private val _isPinned = MutableStateFlow(false)
    private val _isArchived = MutableStateFlow(false)
    private val _color = MutableStateFlow(NoteColor.NONE)
    private val _tags = MutableStateFlow<List<Tag>>(emptyList())
    private var clearSaveFeedback: Job? = null
    private val _saveState = MutableStateFlow(SaveState.IDLE)

    // Surfaced in the editor when 设置 · 便签日期 asks for them.
    private val _createdAt = MutableStateFlow(System.currentTimeMillis())
    private val _updatedAt = MutableStateFlow(System.currentTimeMillis())

    override val title: StateFlow<String> = _title.asStateFlow()
    override val content: StateFlow<String> = _content.asStateFlow()
    override val isPinned: StateFlow<Boolean> = _isPinned.asStateFlow()
    override val isArchived: StateFlow<Boolean> = _isArchived.asStateFlow()
    override val color: StateFlow<NoteColor> = _color.asStateFlow()
    val tags: StateFlow<List<Tag>> = _tags.asStateFlow()
    override val saveState: StateFlow<SaveState> = _saveState.asStateFlow()
    override val createdAt: StateFlow<Long> = _createdAt.asStateFlow()
    override val updatedAt: StateFlow<Long> = _updatedAt.asStateFlow()

    private val _folders = MutableStateFlow<List<Folder>>(emptyList())
    override val folders: StateFlow<List<Folder>> = _folders.asStateFlow()

    private val _folderId = MutableStateFlow(initialFolderId)
    override val folderId: StateFlow<String?> = _folderId.asStateFlow()

    /** Fallback for a brand-new note; the live value is [_createdAt]. */
    private var initialCreatedAt = System.currentTimeMillis()
    private val _ready = MutableStateFlow(isNew)
    val ready = _ready.asStateFlow()
    private var hasStoredNote = false
    private var deleted = false
    private val writes = Mutex()

    /**
     * What is already in the database, so "opening a memo to read it" is not a change.
     *
     * The autosave below watches a combine() of the editor fields, and combine() emits as
     * soon as the note finishes loading. Without a baseline that emission looked like a
     * fresh edit: every memo got rewritten (and its updatedAt bumped) about 600ms after
     * being opened, which also shuffled the 按更新时间 list for no reason.
     */
    private var baseline: Draft = Draft("", "", NoteColor.NONE, emptyList(), initialFolderId)

    init {
        viewModelScope.launch {
            folderRepository.observeAll().collect { _folders.value = it }
        }

        if (noteId != null) {
            viewModelScope.launch {
                noteRepository.getNote(noteId)?.let { note ->
                    hasStoredNote = true
                    initialCreatedAt = note.createdAt
                    _createdAt.value = note.createdAt
                    _updatedAt.value = note.updatedAt
                    _title.value = note.title
                    _content.value = note.content
                    _isPinned.value = note.isPinned
                    _isArchived.value = note.isArchived
                    _color.value = note.color
                    _folderId.value = note.folderId
                    _tags.value = note.tags
                    baseline = Draft(note.title, note.content, note.color, note.tags, note.folderId)
                }
                _ready.value = true
            }
        }

        // 自动保存：stop typing for 600 ms and the memo is persisted. The folder is part of
        // the draft on purpose: the previous version wrote 移动到文件夹 straight to the
        // database and then rebuilt the row from a Draft that did not carry folderId, so
        // the very next autosave put the memo back into 未分类.
        viewModelScope.launch {
            combine(_title, _content, _color, _tags, _folderId) { t, c, col, tg, folder ->
                Draft(t, c, col, tg, folder)
            }
                .distinctUntilChanged()
                .debounce(600)
                .collect { saveAttempt { ensurePersisted() } }
        }
    }

    override fun onTitleChange(value: String) { _title.value = value }

    override fun onContentChange(value: String) { _content.value = value }

    override fun togglePin() {
        _isPinned.value = !_isPinned.value
        viewModelScope.launch { noteRepository.togglePin(id) }
    }

    /**
     * Moves this memo into a folder, or to 未分类 when [folderId] is null.
     *
     * The write is immediate so closing the editor right after the choice still keeps it.
     * For a memo that has not been persisted yet (a brand-new editor writes nothing until
     * its first non-empty autosave) the update hits zero rows on purpose: the pending
     * draft already carries the folder and the first autosave creates the row with it.
     */
    override fun setFolder(folderId: String?) {
        _folderId.value = folderId
        viewModelScope.launch { noteRepository.setFolder(id, folderId) }
    }

    override fun setColor(color: NoteColor) {
        _color.value = color
    }

    override fun setArchived(archived: Boolean) {
        _isArchived.value = archived
        viewModelScope.launch { noteRepository.setArchived(id, archived) }
    }

    fun addTag(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || _tags.value.any { it.name.equals(trimmed, ignoreCase = true) }) return
        _tags.value = _tags.value + Tag(id = Ids.newId(), name = trimmed)
    }

    fun removeTag(name: String) {
        _tags.value = _tags.value.filterNot { it.name == name }
    }

    override fun flush(onSaved: () -> Unit) = viewModelScope.launch {
        if (saveAttempt { ensurePersisted() }) onSaved()
    }

    override fun delete(onDeleted: () -> Unit) = viewModelScope.launch {
        if (saveAttempt {
            writes.withLock {
                persistCurrentDraft()
                noteRepository.moveToTrash(id)
                deleted = true
            }
        }) onDeleted()
    }

    /** 一键转为待办 from the memo screen. */
    fun convertToTodo(firstLine: Boolean, onCreated: (String) -> Unit) = viewModelScope.launch {
        if (!saveAttempt { ensurePersisted() }) return@launch
        val todoId = todoRepository.create(
            title = todoTitle(_title.value, _content.value, firstLine),
            date = com.timetrace.core.data.util.TimeUtils.today(),
            note = _content.value
        )
        onCreated(todoId)
    }

    private suspend fun saveAttempt(action: suspend () -> Unit): Boolean = try {
        action()
        true
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        _saveState.value = SaveState.FAILED
        false
    }

    private suspend fun ensurePersisted() = writes.withLock { persistCurrentDraft() }

    private suspend fun persistCurrentDraft() {
        if (!_ready.value || deleted || (!isNew && !hasStoredNote)) return
        val draft = Draft(_title.value, _content.value, _color.value, _tags.value, _folderId.value)
        if (draft == baseline) return
        if (!hasStoredNote && draft.title.isBlank() && draft.content.isBlank()) return
        persist(draft)
        hasStoredNote = true
    }

    private suspend fun persist(draft: Draft) = coroutineScope {
        clearSaveFeedback?.cancel()
        _saveState.value = SaveState.IDLE
        var slow = false
        val feedback = launch {
            delay(1_000)
            slow = true
            _saveState.value = SaveState.SAVING
        }
        try {
            writeDraft(draft)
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

    private suspend fun writeDraft(draft: Draft) {
        val now = System.currentTimeMillis()
        val existing = if (isNew) null else noteRepository.getNote(id)
        noteRepository.save(
            Note(
                id = id,
                title = draft.title,
                content = draft.content,
                createdAt = existing?.createdAt ?: initialCreatedAt,
                updatedAt = now,
                isPinned = _isPinned.value,
                isArchived = _isArchived.value,
                color = draft.color,
                folderId = draft.folderId,
                tags = draft.tags
            )
        )
        _createdAt.value = existing?.createdAt ?: initialCreatedAt
        _updatedAt.value = now
        baseline = draft
    }

    private data class Draft(
        val title: String,
        val content: String,
        val color: NoteColor,
        val tags: List<Tag>,
        /** Part of the draft so a folder move is saved by the same autosave as the text. */
        val folderId: String?
    )

}

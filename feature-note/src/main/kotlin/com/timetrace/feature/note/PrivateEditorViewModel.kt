package com.timetrace.feature.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.repository.PrivateNoteRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Editor state for one private memo.
 *
 * Two things differ from [NoteEditorViewModel] because the row is encrypted:
 *
 *  - loading can legitimately fail. A locked vault makes [PrivateNoteRepository.getNote] return
 *    null, and the screen must say "this memo cannot be opened" instead of pretending it is
 *    empty and letting the user type over it;
 *  - a save can fail *after* typing started. When the vault locks mid-edit the write is
 *    refused, and [locked] freezes the fields so the visible text is not silently discarded
 *    while the user keeps typing.
 *
 * The autosave reads and writes the note through [PrivateNoteRepository], which re-encrypts on
 * every write; the debounce and the baseline follow the public editor so opening a memo still
 * does not bump its timestamp.
 */
@OptIn(FlowPreview::class)
class PrivateEditorViewModel(private val privateNotes: PrivateNoteRepository) : ViewModel() {

    enum class LoadState { LOADING, READY, UNAVAILABLE }

    enum class SaveState { IDLE, SAVING, SAVED }

    private val _title = MutableStateFlow("")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _content = MutableStateFlow("")
    val content: StateFlow<String> = _content.asStateFlow()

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

    init {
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
                        persist(draft)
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

    private suspend fun persist(draft: Draft) {
        val current = note ?: return
        _saveState.value = SaveState.SAVING
        val saved = privateNotes.save(current.copy(title = draft.title, content = draft.content))
        if (!saved) {
            // The vault locked between two keystrokes. Stop autosaving and freeze the editor:
            // re-encrypting with no session key is impossible, so the only honest state is
            // "your change is not on disk".
            _locked.value = true
            _saveState.value = SaveState.IDLE
            _messages.tryEmit("隐私已上锁，改动没有保存")
            return
        }
        note = current.copy(title = draft.title, content = draft.content)
        baseline = draft
        _saveState.value = SaveState.SAVED
    }

    private data class Draft(val title: String, val content: String)
}

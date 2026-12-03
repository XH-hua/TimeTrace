package com.timetrace.feature.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.repository.NoteRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The other half of the 归档 action: everything the list page and the editor can hide,
 * this page can bring back.
 */
class ArchiveViewModel(private val noteRepository: NoteRepository) : ViewModel() {

    /** Archived, non-deleted memos only; the DAO query already filters both flags. */
    val notes: StateFlow<List<Note>> = noteRepository.observeArchived()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    /**
     * Unarchiving removes the row from this page, which on its own looks like a failed tap.
     * The message is what tells the user the memo went back to the main list instead.
     */
    fun unarchive(id: String) = viewModelScope.launch {
        noteRepository.setArchived(id, false)
        _messages.tryEmit("已取消归档")
    }
}

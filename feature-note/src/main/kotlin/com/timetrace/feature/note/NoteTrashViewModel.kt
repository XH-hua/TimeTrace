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

class NoteTrashViewModel(private val noteRepository: NoteRepository) : ViewModel() {

    val notes: StateFlow<List<Note>> = noteRepository.observeTrash()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    fun restore(id: String) = restore(setOf(id))

    fun restore(ids: Set<String>) = viewModelScope.launch {
        ids.forEach { noteRepository.restore(it) }
        _messages.tryEmit("已恢复")
    }

    fun deleteForever(id: String) = deleteForever(setOf(id))

    fun deleteForever(ids: Set<String>) = viewModelScope.launch {
        ids.forEach { noteRepository.deleteForever(it) }
        _messages.tryEmit("已永久删除")
    }

    fun emptyTrash() = viewModelScope.launch {
        noteRepository.emptyTrash()
        _messages.tryEmit("回收站已清空")
    }
}

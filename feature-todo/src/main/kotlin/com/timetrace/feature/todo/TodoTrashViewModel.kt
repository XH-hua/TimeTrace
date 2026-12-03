package com.timetrace.feature.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.Todo
import com.timetrace.core.data.repository.TodoRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TodoTrashViewModel(private val todoRepository: TodoRepository) : ViewModel() {

    val todos: StateFlow<List<Todo>> = todoRepository.observeTrash()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    fun restore(id: String) = viewModelScope.launch {
        todoRepository.restore(id)
        _messages.tryEmit("已恢复")
    }

    fun deleteForever(id: String) = viewModelScope.launch {
        todoRepository.deleteForever(id)
        _messages.tryEmit("已永久删除")
    }

    fun emptyTrash() = viewModelScope.launch {
        todoRepository.emptyTrash()
        _messages.tryEmit("回收站已清空")
    }
}

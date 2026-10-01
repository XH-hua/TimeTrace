package com.timetrace.feature.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.Todo
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.util.TimeUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodoDayUiState(
    val date: Long = TimeUtils.today(),
    val active: List<Todo> = emptyList(),
    val completed: List<Todo> = emptyList(),
    val completedCollapsed: Boolean = false
) {
    val total: Int get() = active.size + completed.size
    val doneCount: Int get() = completed.size
}

@OptIn(ExperimentalCoroutinesApi::class)
class TodoDayViewModel(private val todoRepository: TodoRepository) : ViewModel() {

    private val _date = MutableStateFlow(TimeUtils.today())
    val date: StateFlow<Long> = _date.asStateFlow()

    private val _collapsed = MutableStateFlow(false)

    /** Emits when an action needs to tell the user something. */
    private val _messages = MutableStateFlow<String?>(null)
    val messages: StateFlow<String?> = _messages.asStateFlow()

    val uiState: StateFlow<TodoDayUiState> = combine(
        _date.flatMapLatest { todoRepository.observeByDate(it) },
        _date,
        _collapsed
    ) { todos, date, collapsed ->
        TodoDayUiState(
            date = date,
            active = todos.filterNot { it.isDone },
            completed = todos.filter { it.isDone },
            completedCollapsed = collapsed
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodoDayUiState())

    fun selectDate(date: Long) { _date.value = TimeUtils.startOfDay(date) }

    fun shiftDay(days: Long) { _date.value = TimeUtils.shiftDays(_date.value, days) }

    fun goToday() { _date.value = TimeUtils.today() }

    fun toggleCompletedSection() { _collapsed.value = !_collapsed.value }

    fun toggleDone(id: String) = viewModelScope.launch { todoRepository.toggleDone(id) }

    fun delete(id: String) = viewModelScope.launch {
        todoRepository.moveToTrash(id)
        _messages.value = "已删除待办"
    }

    /** 过期自动顺延: pushes everything unfinished from before today onto today. */
    fun rollOverOverdue() = viewModelScope.launch {
        val today = TimeUtils.today()
        val moved = todoRepository.pendingTodos().filter { it.date < today }
        moved.forEach { todoRepository.moveToDate(it.id, today) }
        _messages.value = if (moved.isEmpty()) "没有需要顺延的待办" else "已顺延 ${moved.size} 条待办"
    }

    fun consumeMessage() { _messages.value = null }
}

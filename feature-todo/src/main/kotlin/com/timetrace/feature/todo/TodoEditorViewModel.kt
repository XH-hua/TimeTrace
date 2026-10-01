package com.timetrace.feature.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.Priority
import com.timetrace.core.data.model.RepeatRule
import com.timetrace.core.data.model.Todo
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.util.Ids
import com.timetrace.core.data.util.TimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Everything the todo editor form holds. */
data class TodoEditorState(
    val id: String,
    val title: String = "",
    val note: String = "",
    val date: Long = TimeUtils.today(),
    val priority: Priority = Priority.NORMAL,
    val reminderEnabled: Boolean = false,
    val reminderAt: Long? = null,
    val repeat: RepeatRule = RepeatRule.NONE,
    val isNew: Boolean = true,
    val loaded: Boolean = false
)

class TodoEditorViewModel(
    private val todoRepository: TodoRepository,
    todoId: String?,
    initialDate: Long
) : ViewModel() {

    private val _state = MutableStateFlow(
        TodoEditorState(id = todoId ?: Ids.newId(), date = TimeUtils.startOfDay(initialDate), isNew = todoId == null)
    )
    val state: StateFlow<TodoEditorState> = _state.asStateFlow()

    init {
        if (todoId != null) {
            viewModelScope.launch {
                todoRepository.getTodo(todoId)?.let { todo ->
                    _state.value = TodoEditorState(
                        id = todo.id,
                        title = todo.title,
                        note = todo.note,
                        date = todo.date,
                        priority = todo.priority,
                        reminderEnabled = todo.reminderEnabled,
                        reminderAt = todo.reminderAt,
                        repeat = todo.repeat,
                        isNew = false,
                        loaded = true
                    )
                }
            }
        }
    }

    fun onTitleChange(value: String) { _state.value = _state.value.copy(title = value) }
    fun onNoteChange(value: String) { _state.value = _state.value.copy(note = value) }
    fun onDateChange(date: Long) { _state.value = _state.value.copy(date = TimeUtils.startOfDay(date)) }
    fun onPriorityChange(priority: Priority) { _state.value = _state.value.copy(priority = priority) }
    fun onRepeatChange(repeat: RepeatRule) { _state.value = _state.value.copy(repeat = repeat) }

    fun onReminderToggle(enabled: Boolean) {
        val current = _state.value
        val fallback = current.reminderAt ?: defaultReminderFor(current.date)
        _state.value = current.copy(reminderEnabled = enabled, reminderAt = if (enabled) fallback else null)
    }

    fun onReminderTimeChange(millis: Long) {
        _state.value = _state.value.copy(reminderAt = millis, reminderEnabled = true)
    }

    private fun defaultReminderFor(date: Long): Long {
        // Default to 09:00 on the chosen day, or one minute from now when that is past.
        val nine = date + 9 * 3_600_000L
        return if (nine > System.currentTimeMillis() + 60_000L) nine else System.currentTimeMillis() + 60_000L
    }

    /** Returns the saved todo id through [onSaved]; a blank title is rejected. */
    fun save(onSaved: (String) -> Unit) = viewModelScope.launch {
        val current = _state.value
        val title = current.title.trim()
        if (title.isEmpty()) return@launch

        val reminderAt = if (current.reminderEnabled) current.reminderAt else null
        val now = System.currentTimeMillis()

        if (current.isNew) {
            val id = todoRepository.create(
                title = title,
                date = current.date,
                note = current.note,
                priority = current.priority,
                reminderAt = reminderAt,
                repeat = current.repeat
            )
            onSaved(id)
        } else {
            val existing = todoRepository.getTodo(current.id)
            todoRepository.save(
                Todo(
                    id = current.id,
                    title = title,
                    note = current.note,
                    date = current.date,
                    isDone = existing?.isDone ?: false,
                    doneAt = existing?.doneAt,
                    reminderAt = reminderAt,
                    reminderEnabled = reminderAt != null,
                    priority = current.priority,
                    sortOrder = existing?.sortOrder ?: 0,
                    repeat = current.repeat,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now
                )
            )
            onSaved(current.id)
        }
    }

    fun delete(onDeleted: () -> Unit) = viewModelScope.launch {
        if (!_state.value.isNew) todoRepository.moveToTrash(_state.value.id)
        onDeleted()
    }
}

package com.timetrace.feature.focus

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.FocusKind
import com.timetrace.core.data.model.Todo
import com.timetrace.core.data.repository.FocusRepository
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.data.settings.FocusFlow
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.util.TimeUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FocusScreenState(
    val timer: FocusTimerState = FocusTimerState(),
    val todayTodos: List<Todo> = emptyList(),
    val focusMinutesToday: Int = 0,
    val roundsToday: Int = 0,
    val dailyGoalMinutes: Int = 120,
    val focusFlow: FocusFlow = FocusFlow.AUTO_BREAK,
    /** Configured focus length; the screen seeds its duration picker from this. */
    val focusMinutes: Int = 25
)

class FocusViewModel(
    private val todoRepository: TodoRepository,
    focusRepository: FocusRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val today = TimeUtils.today()

    private val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val todosToday: StateFlow<List<Todo>> = todoRepository.observeByDate(today)
        .map { list -> list.filterNot { it.isDone } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val minutesToday: StateFlow<Int> = focusRepository.observeFocusMinutes(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val roundsToday: StateFlow<Int> = focusRepository.observeFocusRounds(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val state: StateFlow<FocusScreenState> = kotlinx.coroutines.flow.combine(
        FocusTimer.state,
        todosToday,
        minutesToday,
        roundsToday,
        settings
    ) { timer, todos, minutes, rounds, prefs ->
        FocusScreenState(
            timer = timer,
            todayTodos = todos,
            focusMinutesToday = minutes,
            roundsToday = rounds,
            dailyGoalMinutes = prefs.dailyFocusGoalMinutes,
            focusFlow = prefs.focusFlow,
            focusMinutes = prefs.focusMinutes
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusScreenState())

    fun start(context: Context, todo: Todo?, minutes: Int?, kind: FocusKind = FocusKind.FOCUS) {
        FocusTimer.start(todo?.id, todo?.title, kind, minutes)
        FocusService.start(context)
        // Remember the length that was actually used so 设置 and this screen agree.
        if (kind == FocusKind.FOCUS && minutes != null) {
            viewModelScope.launch { settingsRepository.setFocusMinutes(minutes) }
        }
    }

    /**
     * Starts the phase the timer is already parked on. Used to begin a break after a
     * focus round: the todo link is carried over from the timer state, not from the
     * screen, so it survives even if that todo left today's list.
     */
    fun startPendingPhase(context: Context) {
        val pending = FocusTimer.state.value
        FocusTimer.start(pending.todoId, pending.todoTitle, pending.phase, null)
        FocusService.start(context)
    }

    fun resume(context: Context) {
        FocusTimer.resume()
        FocusService.start(context)
    }

    fun pause() = FocusTimer.pause()

    fun toggle(context: Context) {
        FocusTimer.toggle()
        if (FocusTimer.state.value.isRunning) FocusService.start(context)
    }

    fun abandon(context: Context) {
        FocusTimer.abandon()
        FocusService.stop(context)
    }

    fun skip(context: Context) {
        FocusTimer.skip()
        if (FocusTimer.state.value.hasSession) FocusService.start(context) else FocusService.stop(context)
    }

    /** Marks the todo linked to the finished round as done. */
    fun completeLinkedTodo() = viewModelScope.launch { FocusTimer.completeLinkedTodo() }

    fun setFocusFlow(flow: FocusFlow) = viewModelScope.launch {
        settingsRepository.setFocusFlow(flow)
    }
}

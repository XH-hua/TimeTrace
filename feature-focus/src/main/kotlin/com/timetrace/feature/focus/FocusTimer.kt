package com.timetrace.feature.focus

import android.content.Context
import com.timetrace.core.data.model.FocusKind
import com.timetrace.core.data.model.FocusSession
import com.timetrace.core.data.repository.FocusRepository
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.data.settings.FocusFlow
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.util.Ids
import com.timetrace.core.data.util.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Everything the pomodoro screen and the foreground notification need to render. */
data class FocusTimerState(
    val phase: FocusKind = FocusKind.FOCUS,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val hasSession: Boolean = false,
    val completedRounds: Int = 0,
    val todoId: String? = null,
    val todoTitle: String? = null
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else 1f - remainingSeconds.toFloat() / totalSeconds

    val isFocusPhase: Boolean get() = phase == FocusKind.FOCUS
}

val FocusTimerState.prefersCompactNavigation: Boolean get() = hasSession || !isFocusPhase

/**
 * The pomodoro state machine.
 *
 * Timing is anchored to wall-clock instants ([endAtMillis]) rather than to a decrementing
 * counter, so a process kill, a long GC pause or a doze window cannot make the timer
 * drift — on return the remaining time is simply recomputed from the clock.
 */
object FocusTimer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(FocusTimerState())
    val state: StateFlow<FocusTimerState> = _state.asStateFlow()

    private lateinit var focusRepository: FocusRepository
    private lateinit var todoRepository: TodoRepository
    private lateinit var settingsRepository: SettingsRepository
    private var appContext: Context? = null

    @Volatile
    private var cachedSettings = AppSettings()

    private var endAtMillis = 0L
    private var remainingMillis = 0L
    private var phaseStartAt = 0L
    private var tickJob: Job? = null
    private var roundsInCycle = 0

    val isInitialised: Boolean get() = appContext != null

    fun init(
        context: Context,
        focus: FocusRepository,
        todos: TodoRepository,
        settings: SettingsRepository
    ) {
        if (appContext != null) return
        appContext = context.applicationContext
        focusRepository = focus
        todoRepository = todos
        settingsRepository = settings
        scope.launch { settings.settings.collect { cachedSettings = it } }
    }

    fun minutesFor(kind: FocusKind): Int = when (kind) {
        FocusKind.FOCUS -> cachedSettings.focusMinutes
        FocusKind.SHORT_BREAK -> cachedSettings.shortBreakMinutes
        FocusKind.LONG_BREAK -> cachedSettings.longBreakMinutes
    }

    /** Starts (or restarts) a phase. [minutes] overrides the configured duration. */
    fun start(
        todoId: String?,
        todoTitle: String?,
        kind: FocusKind = FocusKind.FOCUS,
        minutes: Int? = null
    ) {
        val total = (minutes ?: minutesFor(kind)).coerceAtLeast(1)
        val now = System.currentTimeMillis()
        phaseStartAt = now
        endAtMillis = now + total * 60_000L
        remainingMillis = total * 60_000L
        _state.value = FocusTimerState(
            phase = kind,
            totalSeconds = total * 60,
            remainingSeconds = total * 60,
            isRunning = true,
            hasSession = true,
            completedRounds = roundsInCycle,
            todoId = todoId,
            todoTitle = todoTitle
        )
        startTicking()
    }

    fun pause() {
        if (!_state.value.isRunning) return
        remainingMillis = (endAtMillis - System.currentTimeMillis()).coerceAtLeast(0)
        _state.update { it.copy(isRunning = false) }
    }

    fun resume() {
        val current = _state.value
        if (current.isRunning || !current.hasSession) return
        endAtMillis = System.currentTimeMillis() + remainingMillis
        _state.update { it.copy(isRunning = true) }
        startTicking()
    }

    fun toggle() {
        if (_state.value.isRunning) pause() else resume()
    }

    /** Gives up on the current phase. The elapsed time is still recorded as abandoned. */
    fun abandon() {
        val current = _state.value
        tickJob?.cancel()
        tickJob = null
        if (current.hasSession && current.isFocusPhase) {
            val startAt = phaseStartAt
            val elapsed = System.currentTimeMillis() - startAt
            scope.launch { recordSession(current, startAt, completed = false, elapsedMillis = elapsed) }
        }
        _state.value = FocusTimerState(completedRounds = roundsInCycle)
    }

    /** Skips the current phase without recording anything. */
    fun skip() {
        if (!_state.value.hasSession) return
        advance(recordCurrent = false)
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                val current = _state.value
                if (!current.hasSession) break
                val remaining = if (current.isRunning) {
                    (endAtMillis - System.currentTimeMillis()).coerceAtLeast(0)
                } else {
                    remainingMillis
                }
                val seconds = ((remaining + 999L) / 1000L).toInt()
                _state.update { it.copy(remainingSeconds = seconds) }
                if (current.isRunning && remaining <= 0L) {
                    advance(recordCurrent = true)
                }
                delay(250L)
            }
        }
    }

    private fun advance(recordCurrent: Boolean) {
        val current = _state.value
        tickJob?.cancel()
        tickJob = null

        if (current.isFocusPhase) {
            if (recordCurrent) {
                roundsInCycle += 1
                // Snapshot before start() overwrites phaseStartAt/state.
                val startAt = phaseStartAt
                val plannedMillis = current.totalSeconds * 1000L
                scope.launch { recordSession(current, startAt, completed = true, elapsedMillis = plannedMillis) }
            }
        }

        val nextPhase: FocusKind = when {
            current.isFocusPhase ->
                if (roundsInCycle > 0 && roundsInCycle % cachedSettings.longBreakInterval == 0) {
                    FocusKind.LONG_BREAK
                } else {
                    FocusKind.SHORT_BREAK
                }

            else -> FocusKind.FOCUS
        }

        FocusNotifications.notifyPhaseFinished(appContext, current.phase)

        // BUG FIX: a plain "autoStartNext" boolean meant that with it off the break was
        // never actually started — advance() moved the phase to SHORT_BREAK but left
        // hasSession = false, and the only button on screen hard-coded FocusKind.FOCUS.
        // The rest phase was therefore unreachable and the pomodoro was just a timer.
        val autoStart = when (cachedSettings.focusFlow) {
            FocusFlow.AUTO_ALL -> true
            // A focus round rolls into its break; the next focus waits for a tap.
            FocusFlow.AUTO_BREAK -> current.isFocusPhase
            FocusFlow.MANUAL -> false
        }

        if (autoStart) {
            start(current.todoId, current.todoTitle, nextPhase)
        } else {
            val minutes = minutesFor(nextPhase)
            _state.value = FocusTimerState(
                phase = nextPhase,
                totalSeconds = minutes * 60,
                remainingSeconds = minutes * 60,
                isRunning = false,
                hasSession = false,
                completedRounds = roundsInCycle,
                todoId = current.todoId,
                todoTitle = current.todoTitle
            )
        }
    }

    /**
     * Persists one focus round. [state] and [startAt] are passed in rather than read from
     * the live fields, because the next phase may already have overwritten them.
     */
    private suspend fun recordSession(
        state: FocusTimerState,
        startAt: Long,
        completed: Boolean,
        elapsedMillis: Long
    ) {
        if (!::focusRepository.isInitialized) return
        val actualMinutes = (elapsedMillis / 60_000L).toInt()
        if (!completed && actualMinutes <= 0) return
        val now = System.currentTimeMillis()
        runCatching {
            focusRepository.record(
                FocusSession(
                    id = Ids.newId(),
                    todoId = state.todoId,
                    startAt = startAt,
                    endAt = now,
                    date = TimeUtils.startOfDay(startAt),
                    plannedMinutes = state.totalSeconds / 60,
                    actualMinutes = actualMinutes,
                    completed = completed,
                    kind = FocusKind.FOCUS
                )
            )
        }
    }

    /** Called by the UI when a completed focus round should tick its todo off. */
    suspend fun completeLinkedTodo() {
        val todoId = _state.value.todoId ?: return
        if (!isInitialised) return
        runCatching { todoRepository.setDone(todoId, true) }
    }
}

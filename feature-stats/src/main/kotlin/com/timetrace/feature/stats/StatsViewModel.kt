package com.timetrace.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.local.dao.DailyFocusRow
import com.timetrace.core.data.local.dao.DailyTodoStatRow
import com.timetrace.core.data.repository.FocusRepository
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.util.TimeUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/** Which number a heat-map cell represents. */
enum class HeatmapMetric { FOCUS_MINUTES, COMPLETED_TODOS, SCORE }

/** Month grid (7 columns, one screen) or year grid (~53 columns, scrolls sideways). */
enum class HeatmapRange { MONTH, YEAR }

/** One cell of the heat map. [level] is the 0..4 bucket used for colouring. */
data class HeatmapDay(
    val date: Long,
    val value: Int,
    val level: Int,
    val completedTodos: Int,
    val totalTodos: Int,
    val focusMinutes: Int,
    val focusRounds: Int
)

data class HeatmapState(
    val range: HeatmapRange = HeatmapRange.MONTH,
    val metric: HeatmapMetric = HeatmapMetric.FOCUS_MINUTES,
    val anchor: Long = TimeUtils.today(),
    val title: String = "",
    /** Month view: rows of 7 (Monday first); null marks a padding cell. */
    val monthRows: List<List<HeatmapDay?>> = emptyList(),
    /** Year view: columns of 7 (Monday first); null marks a padding cell. */
    val yearColumns: List<List<HeatmapDay?>> = emptyList(),
    val maxValue: Int = 0
)

data class StatsState(
    val date: Long = TimeUtils.today(),
    val doneToday: Int = 0,
    val totalToday: Int = 0,
    val focusMinutesToday: Int = 0,
    val roundsToday: Int = 0,
    val streakDays: Int = 0,
    val weekCompletedTodos: Int = 0,
    val weekFocusMinutes: Int = 0,
    /** Focus minutes for each of the last seven days, oldest first. */
    val lastSevenDays: List<Pair<Long, Int>> = emptyList()
)

class StatsViewModel(
    private val todoRepository: TodoRepository,
    private val focusRepository: FocusRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val today = TimeUtils.today()
    private val weekStart = TimeUtils.shiftDays(
        today,
        -(TimeUtils.toLocalDate(today).dayOfWeek.value - 1).toLong()
    )

    private val _streak = MutableStateFlow(0)
    val streak: StateFlow<Int> = _streak.asStateFlow()

    // ---- overview ------------------------------------------------------------

    val state: StateFlow<StatsState> = combine(
        todoRepository.observeCountByDate(today),
        todoRepository.observeDoneCountByDate(today),
        focusRepository.observeFocusMinutes(today),
        focusRepository.observeFocusRounds(today),
        todoRepository.observeDoneCountBetween(weekStart, today),
        focusRepository.observeFocusMinutesBetween(weekStart, today),
        focusRepository.observeDailyFocus(TimeUtils.shiftDays(today, -6), today),
        _streak
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val totalToday = values[0] as Int
        val doneToday = values[1] as Int
        val minutesToday = values[2] as Int
        val roundsToday = values[3] as Int
        val weekDone = values[4] as Int
        val weekMinutes = values[5] as Int
        val daily = values[6] as List<DailyFocusRow>
        val streak = values[7] as Int

        val byDate = daily.associate { it.date to it.minutes }
        val lastSeven = (6 downTo 0).map { offset ->
            val day = TimeUtils.shiftDays(today, -offset.toLong())
            day to (byDate[day] ?: 0)
        }

        StatsState(
            date = today,
            doneToday = doneToday,
            totalToday = totalToday,
            focusMinutesToday = minutesToday,
            roundsToday = roundsToday,
            streakDays = streak,
            weekCompletedTodos = weekDone,
            weekFocusMinutes = weekMinutes,
            lastSevenDays = lastSeven
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsState())

    // ---- heat map ------------------------------------------------------------

    private val _range = MutableStateFlow(HeatmapRange.MONTH)
    val range: StateFlow<HeatmapRange> = _range.asStateFlow()

    private val _metric = MutableStateFlow(HeatmapMetric.FOCUS_MINUTES)
    val metric: StateFlow<HeatmapMetric> = _metric.asStateFlow()

    /** Set once the user picks a metric or range, so a late restore cannot undo it. */
    private var choiceMade = false

    init {
        // Restore the last viewed combination. Without this the heat map dropped back
        // to 本月 / 专注时长 every time the app was reopened.
        viewModelScope.launch {
            val saved = settingsRepository.settings.first()
            if (choiceMade) return@launch
            _range.value = HeatmapRange.entries.firstOrNull { it.name == saved.heatmapRange }
                ?: HeatmapRange.MONTH
            _metric.value = HeatmapMetric.entries.firstOrNull { it.name == saved.heatmapMetric }
                ?: HeatmapMetric.FOCUS_MINUTES
        }
    }

    private val _anchor = MutableStateFlow(today)

    private val _selectedDay = MutableStateFlow<HeatmapDay?>(null)
    val selectedDay: StateFlow<HeatmapDay?> = _selectedDay.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val heatmap: StateFlow<HeatmapState> = combine(_range, _metric, _anchor) { range, metric, anchor ->
        Triple(range, metric, anchor)
    }.flatMapLatest { triple ->
        val range = triple.first
        val metric = triple.second
        val anchor = triple.third
        val bounds = boundsFor(range, anchor)
        combine(
            focusRepository.observeDailyFocus(bounds.first, bounds.second),
            todoRepository.observeDailyTodoStats(bounds.first, bounds.second)
        ) { focus, todos ->
            buildHeatmap(range, metric, anchor, bounds.first, bounds.second, focus, todos)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HeatmapState())

    fun setRange(range: HeatmapRange) {
        choiceMade = true
        _range.value = range
        _selectedDay.value = null
        viewModelScope.launch { settingsRepository.setHeatmapRange(range.name) }
    }

    fun setMetric(metric: HeatmapMetric) {
        choiceMade = true
        _metric.value = metric
        viewModelScope.launch { settingsRepository.setHeatmapMetric(metric.name) }
    }

    fun shiftPeriod(delta: Long) {
        val current = TimeUtils.toLocalDate(_anchor.value)
        val next = when (_range.value) {
            // Normalise to the first of the period so repeated shifts cannot drift.
            HeatmapRange.MONTH -> current.withDayOfMonth(1).plusMonths(delta)
            HeatmapRange.YEAR -> current.withDayOfYear(1).plusYears(delta)
        }
        _anchor.value = TimeUtils.startOfDay(next)
        _selectedDay.value = null
    }

    fun goToToday() {
        _anchor.value = today
        _selectedDay.value = null
    }

    fun selectDay(day: HeatmapDay?) { _selectedDay.value = day }

    // ---- helpers -------------------------------------------------------------

    internal fun levelOf(value: Int, maxValue: Int): Int = heatmapLevelOf(value, maxValue)

    private fun boundsFor(range: HeatmapRange, anchor: Long): Pair<Long, Long> =
        heatmapBoundsFor(range, anchor)

    private fun buildHeatmap(
        range: HeatmapRange,
        metric: HeatmapMetric,
        anchor: Long,
        from: Long,
        to: Long,
        focus: List<DailyFocusRow>,
        todos: List<DailyTodoStatRow>
    ): HeatmapState = buildHeatmapState(range, metric, anchor, from, to, focus, todos)

    init {
        refreshStreak()
    }

    fun refreshStreak() = viewModelScope.launch { computeStreak() }

    /**
     * Consecutive days of activity. A day counts when a todo was completed or a focus
     * round was recorded; the run may start today or yesterday so an unfinished today
     * does not wipe the streak.
     */
    private suspend fun computeStreak() {
        val activeDays = mutableSetOf<Long>()
        activeDays += todoRepository.completedDates()
        activeDays += focusRepository.focusDates()

        val today = TimeUtils.today()
        var cursor = when {
            activeDays.contains(today) -> today
            activeDays.contains(TimeUtils.shiftDays(today, -1)) -> TimeUtils.shiftDays(today, -1)
            else -> {
                _streak.value = 0
                return
            }
        }
        var count = 0
        while (activeDays.contains(cursor)) {
            count += 1
            cursor = TimeUtils.shiftDays(cursor, -1)
        }
        _streak.value = count
    }
}

private data class HeatmapDayValue(
    val completed: Int = 0,
    val total: Int = 0,
    val minutes: Int = 0,
    val rounds: Int = 0
)

private fun heatmapMetricValue(metric: HeatmapMetric, value: HeatmapDayValue): Int = when (metric) {
    HeatmapMetric.FOCUS_MINUTES -> value.minutes
    HeatmapMetric.COMPLETED_TODOS -> value.completed
    // Same weighting as DailyStats.score so both screens agree.
    HeatmapMetric.SCORE -> value.completed * 10 + value.minutes
}

/**
 * 0 for nothing (or when there is no positive baseline), otherwise one of four buckets
 * scaled against the busiest day on screen. Uses ceil so a value that is a fifth of the
 * maximum reaches level 1 rather than collapsing onto the same shade as the smallest value.
 */
internal fun heatmapLevelOf(value: Int, maxValue: Int): Int {
    if (value <= 0 || maxValue <= 0) return 0
    return ((value * 4 + maxValue - 1) / maxValue).coerceIn(1, 4)
}

/** Whole weeks (Monday first) covering the period, so the grid never has ragged edges. */
internal fun heatmapBoundsFor(range: HeatmapRange, anchor: Long): Pair<Long, Long> {
    val date = TimeUtils.toLocalDate(anchor)
    return when (range) {
        HeatmapRange.MONTH -> {
            val month = YearMonth.from(date)
            heatmapWeekAligned(month.atDay(1), month.atEndOfMonth())
        }

        HeatmapRange.YEAR -> heatmapWeekAligned(
            LocalDate.of(date.year, 1, 1),
            LocalDate.of(date.year, 12, 31)
        )
    }
}

private fun heatmapWeekAligned(first: LocalDate, last: LocalDate): Pair<Long, Long> {
    val leading = (first.dayOfWeek.value - 1).toLong()
    val trailing = (7 - last.dayOfWeek.value).toLong()
    return TimeUtils.startOfDay(first.minusDays(leading)) to
        TimeUtils.startOfDay(last.plusDays(trailing))
}

private fun heatmapTitleFor(range: HeatmapRange, anchor: Long): String {
    val date = TimeUtils.toLocalDate(anchor)
    return when (range) {
        HeatmapRange.MONTH -> "%d年%d月".format(date.year, date.monthValue)
        HeatmapRange.YEAR -> "%d年".format(date.year)
    }
}

internal fun buildHeatmapState(
    range: HeatmapRange,
    metric: HeatmapMetric,
    anchor: Long,
    from: Long,
    to: Long,
    focus: List<DailyFocusRow>,
    todos: List<DailyTodoStatRow>
): HeatmapState {
    val values = mutableMapOf<Long, HeatmapDayValue>()
    focus.forEach { row ->
        values[row.date] = (values[row.date] ?: HeatmapDayValue()).copy(
            minutes = row.minutes,
            rounds = row.rounds
        )
    }
    todos.forEach { row ->
        values[row.date] = (values[row.date] ?: HeatmapDayValue()).copy(
            completed = row.completed,
            total = row.total
        )
    }

    val maxValue = values.values.maxOfOrNull { heatmapMetricValue(metric, it) } ?: 0

    val days = ArrayList<HeatmapDay>()
    var cursor = from
    while (cursor <= to) {
        val value = values[cursor]
        val amount = heatmapMetricValue(metric, value ?: HeatmapDayValue())
        days += HeatmapDay(
            date = cursor,
            value = amount,
            level = heatmapLevelOf(amount, maxValue),
            completedTodos = value?.completed ?: 0,
            totalTodos = value?.total ?: 0,
            focusMinutes = value?.minutes ?: 0,
            focusRounds = value?.rounds ?: 0
        )
        cursor = TimeUtils.shiftDays(cursor, 1)
    }

    val weeks = days.chunked(7)
    return HeatmapState(
        range = range,
        metric = metric,
        anchor = anchor,
        title = heatmapTitleFor(range, anchor),
        monthRows = if (range == HeatmapRange.MONTH) weeks else emptyList(),
        yearColumns = if (range == HeatmapRange.YEAR) weeks else emptyList(),
        maxValue = maxValue
    )
}

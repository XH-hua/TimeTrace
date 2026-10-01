package com.timetrace.core.data.model

/** The "today at a glance" card on the stats tab. */
data class HomeOverview(
    val completedTodos: Int = 0,
    val totalTodos: Int = 0,
    val focusMinutes: Int = 0,
    val focusRounds: Int = 0,
    val streakDays: Int = 0,
    val weekCompletedTodos: Int = 0,
    val weekFocusMinutes: Int = 0
) {
    val averageFocusMinutesPerDay: Int
        get() = weekFocusMinutes / 7
}

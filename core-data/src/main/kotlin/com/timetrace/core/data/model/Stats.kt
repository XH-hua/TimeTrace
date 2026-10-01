package com.timetrace.core.data.model

/** Aggregated numbers for a single day, used by the overview and the heat map. */
data class DailyStats(
    val date: Long,
    val completedTodos: Int = 0,
    val totalTodos: Int = 0,
    val focusMinutes: Int = 0,
    val focusRounds: Int = 0
) {
    /**
     * Combined score used by the heat map when the metric is "综合得分".
     * Completed todo counts 10 points, each focused minute counts 1.
     */
    val score: Int get() = completedTodos * 10 + focusMinutes
}

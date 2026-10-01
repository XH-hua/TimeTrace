package com.timetrace.core.data.model

/** Which phase of the pomodoro cycle a record describes. */
enum class FocusKind { FOCUS, SHORT_BREAK, LONG_BREAK }

/** One completed (or abandoned) pomodoro interval. */
data class FocusSession(
    val id: String,
    val todoId: String? = null,
    val todoTitle: String? = null,
    val startAt: Long,
    val endAt: Long? = null,
    val date: Long,
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val completed: Boolean,
    val kind: FocusKind = FocusKind.FOCUS,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
)

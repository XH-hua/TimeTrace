package com.timetrace.core.data.model

/** Todo importance. Persisted as its [ordinal]. */
enum class Priority { NORMAL, IMPORTANT, URGENT }

/** Simple recurrence rules. */
enum class RepeatRule { NONE, DAILY, WEEKLY, MONTHLY }

/** A scheduled task belonging to one calendar day. */
data class Todo(
    val id: String,
    val title: String = "",
    val note: String = "",
    val date: Long,
    val isDone: Boolean = false,
    val doneAt: Long? = null,
    val reminderAt: Long? = null,
    val reminderEnabled: Boolean = false,
    val priority: Priority = Priority.NORMAL,
    val sortOrder: Int = 0,
    val repeat: RepeatRule = RepeatRule.NONE,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val tags: List<Tag> = emptyList()
)

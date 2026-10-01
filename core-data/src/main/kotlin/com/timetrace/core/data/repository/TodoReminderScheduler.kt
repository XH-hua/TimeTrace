package com.timetrace.core.data.repository

import com.timetrace.core.data.model.Todo

/**
 * Platforms alarms live outside the data layer, but the database is the single source of
 * truth for reminders. Implementing this interface lets [TodoRepository] keep the two in
 * step on every write, instead of relying on each call site to remember.
 */
interface TodoReminderScheduler {
    /** Registers (or replaces) the alarm for [todo]. */
    fun schedule(todo: Todo)

    /** Drops any alarm registered for [todoId]. */
    fun cancel(todoId: String)
}

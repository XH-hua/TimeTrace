package com.timetrace.feature.todo.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.timetrace.core.data.model.Todo
import com.timetrace.core.data.repository.TodoReminderScheduler
import com.timetrace.core.data.repository.TodoRepository

/**
 * Wraps AlarmManager. Exact alarms are used when the platform allows it; otherwise the
 * app falls back to an inexact wake-up so a reminder is never silently dropped.
 */
class ReminderScheduler(private val context: Context) : TodoReminderScheduler {

    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    override fun schedule(todo: Todo) {
        val at = todo.reminderAt ?: return
        if (!todo.reminderEnabled || todo.isDone) {
            cancel(todo.id)
            return
        }
        if (at <= System.currentTimeMillis()) {
            cancel(todo.id)
            return
        }
        val pending = pendingIntent(todo.id, todo.title)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager?.canScheduleExactAlarms() == true
        runCatching {
            if (canExact) {
                alarmManager?.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            } else {
                alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            }
        }
    }

    override fun cancel(todoId: String) {
        val pending = existingPendingIntent(todoId)
        if (pending != null) {
            alarmManager?.cancel(pending)
            pending.cancel()
        }
    }

    /** Snooze used by the "稍后提醒" notification action. */
    fun snooze(todo: Todo, minutes: Int = 10) {
        val at = System.currentTimeMillis() + minutes * 60_000L
        val pending = pendingIntent(todo.id, todo.title)
        runCatching {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager?.canScheduleExactAlarms() == true
            if (canExact) {
                alarmManager?.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            } else {
                alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            }
        }
    }

    /** Re-arms every pending reminder; used after boot and after a package replace. */
    suspend fun rescheduleAll(repository: TodoRepository) {
        repository.pendingReminders().forEach { schedule(it) }
    }

    private fun pendingIntent(todoId: String, title: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_REMIND
            putExtra(ReminderReceiver.EXTRA_TODO_ID, todoId)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
        }
        return PendingIntent.getBroadcast(
            context,
            todoId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Returns the already-registered alarm intent, or null when there is none. */
    private fun existingPendingIntent(todoId: String): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_REMIND
            putExtra(ReminderReceiver.EXTRA_TODO_ID, todoId)
        }
        return PendingIntent.getBroadcast(
            context,
            todoId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

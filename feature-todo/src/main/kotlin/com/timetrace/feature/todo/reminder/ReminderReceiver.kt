package com.timetrace.feature.todo.reminder

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.timetrace.core.data.di.AppGraph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles three things: firing a reminder, the 完成 action and the 稍后提醒 action.
 * Work is done through goAsync() because the receiver does not own a lifecycle.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val todoId = intent.getStringExtra(EXTRA_TODO_ID) ?: return
        val pending = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = AppGraph.container.todos
                when (action) {
                    ACTION_REMIND -> {
                        val todo = repository.getTodo(todoId) ?: return@launch
                        if (todo.isDone || todo.isDeleted) return@launch
                        TodoNotifications.showReminder(
                            appContext,
                            todoId,
                            todo.title.ifBlank { "待办提醒" },
                            todo.note,
                            notificationId(todoId)
                        )
                    }

                    ACTION_COMPLETE -> {
                        repository.setDone(todoId, true)
                        TodoNotifications.cancel(appContext, notificationId(todoId))
                    }

                    ACTION_SNOOZE -> {
                        repository.getTodo(todoId)?.let { todo ->
                            repository.setReminder(todoId, true, System.currentTimeMillis() + 10 * 60_000L)
                            ReminderScheduler(appContext).snooze(todo, minutes = 10)
                        }
                        TodoNotifications.cancel(appContext, notificationId(todoId))
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.timetrace.action.REMIND"
        const val ACTION_COMPLETE = "com.timetrace.action.COMPLETE_TODO"
        const val ACTION_SNOOZE = "com.timetrace.action.SNOOZE_TODO"
        const val EXTRA_TODO_ID = "extra_todo_id"
        const val EXTRA_TITLE = "extra_title"

        fun notificationId(todoId: String): Int = todoId.hashCode()

        private fun broadcast(context: Context, todoId: String, action: String): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                (todoId + action).hashCode(),
                Intent(context, ReminderReceiver::class.java).apply {
                    this.action = action
                    putExtra(EXTRA_TODO_ID, todoId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        fun completeIntent(context: Context, todoId: String): PendingIntent =
            broadcast(context, todoId, ACTION_COMPLETE)

        fun snoozeIntent(context: Context, todoId: String): PendingIntent =
            broadcast(context, todoId, ACTION_SNOOZE)

        fun openAppIntent(context: Context, todoId: String): PendingIntent {
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent()
            launch.putExtra(EXTRA_TODO_ID, todoId)
            launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            return PendingIntent.getActivity(
                context,
                todoId.hashCode(),
                launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

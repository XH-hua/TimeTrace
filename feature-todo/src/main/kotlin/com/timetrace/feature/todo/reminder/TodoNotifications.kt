package com.timetrace.feature.todo.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.timetrace.feature.todo.R

/** Builds the 待办提醒 notification and its channel. */
object TodoNotifications {

    const val CHANNEL_REMINDERS = "todo_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_REMINDERS) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.channel_todo_reminders),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_todo_reminders_desc)
            }
        )
    }

    /** Shows the reminder, with 完成 and 稍后提醒 actions as the design doc requires. */
    fun showReminder(context: Context, todoId: String, title: String, note: String, notificationId: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)
        val completeIntent = ReminderReceiver.completeIntent(context, todoId)
        val snoozeIntent = ReminderReceiver.snoozeIntent(context, todoId)
        val openIntent = ReminderReceiver.openAppIntent(context, todoId)

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_todo)
            .setContentTitle(title)
            .setContentText(note.ifBlank { "该做这件事了" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(note.ifBlank { "该做这件事了" }))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .addAction(0, context.getString(R.string.action_complete), completeIntent)
            .addAction(0, context.getString(R.string.action_snooze), snoozeIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission can be revoked after the reminder was scheduled.
        }
    }

    fun cancel(context: Context, notificationId: Int) {
        runCatching { NotificationManagerCompat.from(context).cancel(notificationId) }
    }
}

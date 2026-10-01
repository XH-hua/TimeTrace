package com.timetrace.feature.focus

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.timetrace.core.data.model.FocusKind
import com.timetrace.core.data.util.TimeUtils

/** The pomodoro notification: remaining time plus pause/resume and give-up actions. */
object FocusNotifications {

    const val CHANNEL_FOCUS = "focus_timer"
    const val NOTIFICATION_ID = 4201

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_FOCUS) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_FOCUS,
                "专注计时",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "专注进行时显示剩余时间"
                setShowBadge(false)
            }
        )
    }

    fun buildOngoing(context: Context, state: FocusTimerState): android.app.Notification {
        ensureChannel(context)
        val title = when {
            !state.isFocusPhase -> if (state.phase == FocusKind.LONG_BREAK) "长休息" else "短休息"
            state.isRunning -> "专注中"
            else -> "已暂停"
        }
        val text = "${TimeUtils.formatCountdown(state.remainingSeconds * 1000L)} · " +
            (state.todoTitle?.takeIf { it.isNotBlank() } ?: "自由专注")

        val toggleIntent = PendingIntent.getService(
            context,
            1,
            Intent(context, FocusService::class.java).setAction(FocusService.ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            context,
            2,
            Intent(context, FocusService::class.java).setAction(FocusService.ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val contentIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.let { launch ->
                launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                PendingIntent.getActivity(
                    context,
                    3,
                    launch,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

        return NotificationCompat.Builder(context, CHANNEL_FOCUS)
            .setSmallIcon(com.timetrace.feature.focus.R.drawable.ic_notification_focus)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(contentIntent)
            .addAction(0, if (state.isRunning) "暂停" else "继续", toggleIntent)
            .addAction(0, "放弃", stopIntent)
            .build()
    }

    /** Fired when a phase runs out; the service goes away right after. */
    fun notifyPhaseFinished(context: Context?, finished: FocusKind) {
        if (context == null) return
        ensureChannel(context)
        val title = if (finished == FocusKind.FOCUS) "专注完成" else "休息结束"
        val text = if (finished == FocusKind.FOCUS) "休息一下吧，你已经完成一轮专注" else "回到专注，继续推进"
        val notification = NotificationCompat.Builder(context, CHANNEL_FOCUS)
            .setSmallIcon(com.timetrace.feature.focus.R.drawable.ic_notification_focus)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID + 1, notification)
        }
    }

    fun cancel(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) }
    }
}

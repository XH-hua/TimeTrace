package com.timetrace.feature.focus

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.content.pm.PackageManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.timetrace.core.data.model.FocusKind
import com.timetrace.core.data.util.TimeUtils

/**
 * The pomodoro's two notifications: the silent countdown and the one that has to be noticed.
 *
 * They live on **two channels**, and that is the whole point of this file. A single channel
 * carries a single importance, and importance is the only thing the platform lets decide
 * whether a notification beeps, vibrates or pops up — and it cannot be changed after the
 * channel exists. The countdown had to be `IMPORTANCE_LOW`/silent (it updates every second;
 * anything louder would be a metronome), so the "time is up" notification inherited that
 * silence: the timer ended, the shade quietly gained a line, and the person holding the phone
 * noticed nothing. Reported on a Xiaomi, reproducible on any device.
 *
 * [CHANNEL_ALERT] fixes that with its own id: a fresh channel is granted `IMPORTANCE_HIGH` at
 * creation time, so it may show a heads-up banner, play the sound and vibrate. The id is
 * deliberately not reused from the old one — existing installs already hold `focus_timer` at
 * LOW, and re-creating it would keep the silence.
 */
object FocusNotifications {

    /** The silent countdown. Never used for anything that needs to be noticed. */
    const val CHANNEL_FOCUS = "focus_timer"

    /** A phase ran out. High importance on purpose: this is the one that must be heard. */
    const val CHANNEL_ALERT = "focus_alert"

    const val NOTIFICATION_ID = 4201

    /** Distinct from [NOTIFICATION_ID] so cancelling the countdown never cancels the alert. */
    const val ALERT_NOTIFICATION_ID = 4202

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        if (manager.getNotificationChannel(CHANNEL_FOCUS) == null) {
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

        if (manager.getNotificationChannel(CHANNEL_ALERT) == null) {
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ALERT,
                    "计时结束提醒",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "一轮专注或休息结束时提醒你"
                    // 铃声与震动都显式给出：IMPORTANCE_HIGH 默认会响，但只在创建渠道那一刻
                    // 生效一次；显式写出来，渠道被系统重建时行为也确定。
                    setSound(
                        sound,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    enableVibration(true)
                    setShowBadge(true)
                }
            )
        }
    }

    /**
     * Whether anything this app posts can actually reach the user.
     *
     * Two separate switches, and the settings page distinguishes them because the fix is in a
     * different place: the runtime permission (Android 13+), and the per-app switch the user
     * can turn off in system settings. A channel the user muted is a third failure mode that
     * the platform does not expose from the app without naming the channel, so it is mentioned
     * in the hint rather than detected.
     */
    fun notificationsBlocked(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) return true
        }
        return !NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** Whether the alert channel exists and is allowed to be loud. */
    fun alertChannelMuted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        val channel = manager.getNotificationChannel(CHANNEL_ALERT) ?: return false
        return channel.importance <= NotificationManager.IMPORTANCE_LOW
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

        return NotificationCompat.Builder(context, CHANNEL_FOCUS)
            .setSmallIcon(com.timetrace.feature.focus.R.drawable.ic_notification_focus)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openAppIntent(context, 3))
            .addAction(0, if (state.isRunning) "暂停" else "继续", toggleIntent)
            .addAction(0, "放弃", stopIntent)
            .build()
    }

    /**
     * Fired when a phase runs out; the service goes away right after in manual mode.
     *
     * `CATEGORY_ALARM` is set even though this is not a clock alarm: it is the one category
     * that says "the user is waiting for this", and several OEM skins (MIUI among them) sort
     * and de-prioritise notifications by it. The intent is a plain "open the app", because the
     * phase that just ended may already have been replaced by the next one.
     */
    fun notifyPhaseFinished(context: Context?, finished: FocusKind) {
        if (context == null) return
        ensureChannel(context)
        val title = if (finished == FocusKind.FOCUS) "专注完成" else "休息结束"
        val text = if (finished == FocusKind.FOCUS) "休息一下吧，你已经完成一轮专注" else "回到专注，继续推进"
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERT)
            .setSmallIcon(com.timetrace.feature.focus.R.drawable.ic_notification_focus)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, 4))
            .build()
        post(context, ALERT_NOTIFICATION_ID) { notification }
    }

    internal inline fun post(context: Context, id: Int, notification: () -> Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        try {
            NotificationManagerCompat.from(context).notify(id, notification())
        } catch (_: SecurityException) {
            // Permission may change while the timer is running. Keep the in-app feedback.
        }
    }

    fun cancel(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) }
    }

    /** Opens the app; null is acceptable to every builder call that takes it. */
    private fun openAppIntent(context: Context, requestCode: Int): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
            launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            PendingIntent.getActivity(
                context,
                requestCode,
                launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
}

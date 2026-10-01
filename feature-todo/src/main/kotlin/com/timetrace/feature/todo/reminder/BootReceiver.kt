package com.timetrace.feature.todo.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.timetrace.core.data.di.AppGraph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * AlarmManager forgets everything across a reboot, so 开机恢复调度 re-arms the pending
 * reminders here.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                TodoNotifications.ensureChannel(appContext)
                ReminderScheduler(appContext).rescheduleAll(AppGraph.container.todos)
            } finally {
                pending.finish()
            }
        }
    }
}

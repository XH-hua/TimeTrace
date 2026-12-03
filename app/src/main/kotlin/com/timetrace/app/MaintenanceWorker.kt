package com.timetrace.app

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.timetrace.core.data.di.AppGraph
import com.timetrace.feature.todo.reminder.ReminderScheduler
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Housekeeping that has to happen even when the user never opens the app: expiring the
 * recycle bin and re-arming reminders the platform may have dropped.
 */
class MaintenanceWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = AppGraph.container
        val settings = container.settings.settings.first()
        runCatching { container.notes.purgeExpiredTrash(settings.trashRetentionDays) }
        // The todo bin has the same retention window; it is a separate table, so the note
        // purge never touched it and deleted todos used to pile up forever.
        runCatching { container.todos.purgeExpiredTrash(settings.trashRetentionDays) }
        // Reading the stored 应用密码 clears it when the Keystore key is gone (device
        // migration, screen-lock reset). Done here as well as in sync so the settings row
        // stops claiming 已设置 even for a user who never opens 坚果云同步 again.
        runCatching { container.settings.syncPassword() }
        runCatching { ReminderScheduler(applicationContext).rescheduleAll(container.todos) }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_NAME = "timetrace-maintenance"

        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<MaintenanceWorker>(12, TimeUnit.HOURS).build()
            runCatching {
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}

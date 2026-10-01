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

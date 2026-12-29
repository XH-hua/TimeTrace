package com.timetrace.app

import android.app.Application
import com.timetrace.core.data.di.AppContainer
import com.timetrace.core.data.di.AppGraph
import com.timetrace.feature.focus.FocusNotifications
import com.timetrace.feature.focus.FocusTimer
import com.timetrace.feature.sync.SyncRepository
import com.timetrace.feature.todo.reminder.ReminderScheduler
import com.timetrace.feature.todo.reminder.TodoNotifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TimeTraceApp : Application() {

    lateinit var container: AppContainer
        private set

    /**
     * Built here rather than inside AppContainer: the sync engine lives in feature-sync,
     * which depends on core-data, so core-data cannot construct it without a cycle.
     */
    lateinit var sync: SyncRepository
        private set

    override fun onCreate() {
        super.onCreate()
        // The data layer owns reminder state; this is the platform half that turns it
        // into real alarms.
        val reminders = ReminderScheduler(this)
        container = AppContainer(this, reminders)
        if (container.restore.needsRecovery) kotlinx.coroutines.runBlocking(Dispatchers.IO) {
            container.restore.recoverInterrupted()
        }
        AppGraph.install(container)
        sync = SyncRepository(container.settings, container.database, reminders)

        // The pomodoro timer lives outside any Activity so it survives configuration
        // changes and screen-off periods.
        FocusTimer.init(this, container.focus, container.todos, container.settings)

        TodoNotifications.ensureChannel(this)
        FocusNotifications.ensureChannel(this)

        // 开机恢复调度 and 回收站自动清理 run through WorkManager.
        MaintenanceWorker.enqueue(this)
        applicationScope.launch {
            runCatching { reminders.rescheduleAll(container.todos) }
        }
    }

    companion object {
        private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

package com.timetrace.feature.focus

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Keeps the pomodoro alive while the screen is off and mirrors the timer into the
 * notification shade. It owns no timing logic of its own — it only renders FocusTimer.
 */
class FocusService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        FocusNotifications.ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> FocusTimer.toggle()
            ACTION_STOP -> {
                FocusTimer.abandon()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        if (!FocusTimer.isInitialised) {
            stopSelf()
            return START_NOT_STICKY
        }

        promoteToForeground(FocusTimer.state.value)
        observeTimer()
        return START_NOT_STICKY
    }

    private fun promoteToForeground(state: FocusTimerState) {
        val notification = FocusNotifications.buildOngoing(this, state)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, FocusNotifications.NOTIFICATION_ID, notification, type)
        }
    }

    private fun observeTimer() {
        collectJob?.cancel()
        collectJob = scope.launch {
            FocusTimer.state.collectLatest { state ->
                if (!state.hasSession) {
                    FocusNotifications.cancel(this@FocusService)
                    stopSelf()
                    return@collectLatest
                }
                runCatching {
                    NotificationManagerCompat.from(this@FocusService)
                        .notify(FocusNotifications.NOTIFICATION_ID, FocusNotifications.buildOngoing(this@FocusService, state))
                }
            }
        }
    }

    override fun onDestroy() {
        collectJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_TOGGLE = "com.timetrace.focus.TOGGLE"
        const val ACTION_STOP = "com.timetrace.focus.STOP"

        fun start(context: Context) {
            val intent = Intent(context, FocusService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FocusService::class.java))
        }
    }
}

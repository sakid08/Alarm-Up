package com.alarmup.app.system.service

import android.app.Service
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import com.alarmup.app.di.MainDispatcher
import com.alarmup.app.domain.model.HistoryReason
import com.alarmup.app.system.notification.AlarmNotificationManager
import com.alarmup.app.system.scheduler.AlarmPendingIntentFactory
import com.alarmup.app.system.scheduler.AlarmScheduler
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.*

@AndroidEntryPoint
class AlarmService : Service() {
    @Inject lateinit var status: com.alarmup.app.domain.gateway.ServiceStatus
    companion object { const val RESERVATION = "com.alarmup.app.RESERVATION" }
    @Inject lateinit var priority: com.alarmup.app.domain.usecase.AlarmPriority
    @Inject lateinit var scheduler: AlarmScheduler
    @Inject lateinit var notifications: AlarmNotificationManager
    @Inject @MainDispatcher lateinit var dispatcher: CoroutineDispatcher
    private val scope by lazy { CoroutineScope(SupervisorJob() + dispatcher) }
    private var wake: PowerManager.WakeLock? = null
    private var owned: String? = null
    private var handling = 0
    private var lastStart = 0

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        status.update(true)
        scope.launch {
            scheduler.active.collect { active ->
                if (active == null) {
                    if (lastStart != 0 && handling == 0) shutdown()
                } else {
                    try {
                        if (active.trigger.key != owned) {
                            owned = active.trigger.key
                            wake?.acquire(active.config.maxPlaySeconds * 1000L + 30_000L)
                        }
                        startForeground(1, notifications.foreground(active))
                    } catch (failure: RuntimeException) {
                        Log.e("AlarmService", "Notification update failed", failure)
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val ticket = intent?.getLongExtra(RESERVATION, 0L) ?: 0L
        val reservation = priority.claim(ticket)
        return try {
            handleStart(intent, startId, reservation)
        } catch (failure: Throwable) {
            priority.release(reservation)
            throw failure
        }
    }

    private fun handleStart(intent: Intent?, startId: Int, reservation: Long): Int {
        lastStart = startId
        scheduler.serviceStarted()
        val trigger = intent?.let(AlarmPendingIntentFactory::read)
        var failed = false
        if (trigger != null) {
            try {
                if (scheduler.active.value == null) startForeground(3, notifications.foreground(null))
                val power = getSystemService(PowerManager::class.java)
                val lock = wake ?: power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AlarmUp:playback")
                    .apply { setReferenceCounted(false) }.also { wake = it }
                if (!lock.isHeld) lock.acquire(30_000L)
            } catch (failure: RuntimeException) {
                Log.e("AlarmService", "Foreground unavailable", failure)
                failed = true
            }
        }
        handling++
        scope.launch {
            try {
                if (trigger != null) {
                    scheduler.deliver(trigger, failed)
                    if (!scope.isActive) scheduler.active.value?.takeIf { it.trigger.at == trigger.at }?.let {
                        withContext(NonCancellable) { scheduler.end(it.trigger.key, HistoryReason.PLAYBACK_ERROR) }
                    }
                }
                if (failed) notifications.failure()
            } catch (failure: Exception) {
                Log.e("AlarmService", "Delivery failed", failure)
                notifications.failure()
            } finally {
                handling--
                if (handling == 0 && scheduler.active.value == null) shutdown()
            }
        }.invokeOnCompletion { priority.release(reservation) }
        return START_NOT_STICKY
    }

    private fun shutdown() {
        owned = null
        wake?.takeIf { it.isHeld }?.release()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelfResult(lastStart)
    }

    override fun onDestroy() {
        status.update(false)
        scope.cancel()
        wake?.takeIf { it.isHeld }?.release()
        scheduler.active.value?.takeIf { it.trigger.key == owned }?.let { session ->
            CoroutineScope(dispatcher).launch { scheduler.end(session.trigger.key, HistoryReason.PLAYBACK_ERROR) }
        }
        super.onDestroy()
    }
}

package com.alarmup.app.system.receiver

import android.content.*
import android.util.Log
import com.alarmup.app.system.scheduler.AlarmPendingIntentFactory
import com.alarmup.app.system.scheduler.AlarmScheduler
import com.alarmup.app.system.service.AlarmService
import com.alarmup.app.system.notification.AlarmNotificationManager
import com.alarmup.app.di.MainDispatcher
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.*

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: AlarmScheduler
    @Inject lateinit var notifications: AlarmNotificationManager
    @Inject @MainDispatcher lateinit var dispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        val trigger = AlarmPendingIntentFactory.read(intent) ?: return
        scheduler.received(trigger)
        try {
            context.startForegroundService(Intent(intent).setClass(context, AlarmService::class.java))
        } catch (failure: RuntimeException) {
            Log.e("AlarmReceiver", "Foreground start failed", failure)
            val pending = goAsync()
            CoroutineScope(dispatcher).launch {
                try {
                    scheduler.deliver(trigger, serviceFailed = true)
                    notifications.failure()
                } finally { pending.finish() }
            }
        }
    }
}

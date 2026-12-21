package com.alarmup.app.system.receiver

import android.content.*
import com.alarmup.app.di.MainDispatcher
import com.alarmup.app.domain.gateway.AlarmEngine
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.*

@AndroidEntryPoint
class AlarmActionReceiver : BroadcastReceiver() {
    @Inject lateinit var engine: AlarmEngine
    @Inject @MainDispatcher lateinit var dispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        val session = engine.active.value ?: return
        val key = session.trigger.key
        if (intent.dataString != "alarmapp://session/$key") return
        val pending = goAsync()
        CoroutineScope(dispatcher).launch {
            try {
                when (intent.action) {
                    STOP -> engine.stop(key)
                    SNOOZE -> engine.snooze(key)
                }
            } catch (failure: Exception) {
                android.util.Log.e("AlarmActionReceiver", "Action failed", failure)
            } finally { pending.finish() }
        }
    }

    companion object {
        const val STOP = "com.alarmup.app.STOP"
        const val SNOOZE = "com.alarmup.app.SNOOZE"
    }
}

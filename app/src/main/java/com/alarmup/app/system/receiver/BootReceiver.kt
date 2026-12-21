package com.alarmup.app.system.receiver

import android.content.*
import android.util.Log
import com.alarmup.app.domain.gateway.AlarmEngine
import com.alarmup.app.domain.model.Recovery
import com.alarmup.app.di.IoDispatcher
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.*

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {
    @Inject lateinit var engine: AlarmEngine
    @Inject @IoDispatcher lateinit var dispatcher: CoroutineDispatcher
    override fun onReceive(context: Context, intent: Intent) {
        val mode = when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> Recovery.BOOT
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> Recovery.CLOCK
            Intent.ACTION_MY_PACKAGE_REPLACED -> Recovery.RESTORE
            android.app.AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> Recovery.ACCESS
            else -> return
        }
        val pending = goAsync()
        CoroutineScope(dispatcher).launch {
            try { engine.reconcile(mode) }
            catch (failure: Exception) { Log.e("BootReceiver", "Recovery failed", failure) }
            finally { pending.finish() }
        }
    }
}

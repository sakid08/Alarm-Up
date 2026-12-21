package com.alarmup.app.system.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.alarmup.app.MainActivity
import com.alarmup.app.domain.gateway.AlarmClockGateway
import com.alarmup.app.domain.model.AlarmTrigger
import com.alarmup.app.domain.model.TriggerKind
import com.alarmup.app.system.receiver.AlarmReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject

class AlarmPendingIntentFactory @Inject constructor(@ApplicationContext private val context: Context) {
    fun alarm(id: Long, kind: TriggerKind, revision: Long = 0, at: Long = 0, lookup: Boolean = false): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java)
            .setData("alarmapp://alarm/$id/$kind".toUri())
            .putExtra("revision", revision).putExtra("at", at)
        val flags = if (lookup) PendingIntent.FLAG_NO_CREATE else PendingIntent.FLAG_UPDATE_CURRENT
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or flags)
    }

    fun show(): PendingIntent = PendingIntent.getActivity(context, 0,
        Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)

    companion object {
        fun read(intent: Intent): AlarmTrigger? {
            val path = intent.data?.pathSegments ?: return null
            if (path.size != 2) return null
            val kind = TriggerKind.entries.find { it.name == path.last() } ?: return null
            val id = path.first().toLongOrNull() ?: return null
            val revision = intent.getLongExtra("revision", -1)
            val at = intent.getLongExtra("at", -1)
            return if (revision >= 0 && at > 0) AlarmTrigger(id, revision, at, kind) else null
        }
    }
}

class AlarmClockGatewayImpl @Inject constructor(
    @ApplicationContext context: Context,
    private val factory: AlarmPendingIntentFactory,
) : AlarmClockGateway {
    private val manager = context.getSystemService(AlarmManager::class.java)
    override fun schedule(id: Long, kind: TriggerKind, revision: Long, at: Instant) {
        if (android.os.Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms())
            throw SecurityException("Missing exact alarm access")
        val time = at.toEpochMilli()
        manager.setAlarmClock(AlarmManager.AlarmClockInfo(time, factory.show()),
            requireNotNull(factory.alarm(id, kind, revision, time)))
    }

    override fun cancel(id: Long, kind: TriggerKind) {
        factory.alarm(id, kind, lookup = true)?.let { manager.cancel(it); it.cancel() }
    }
}

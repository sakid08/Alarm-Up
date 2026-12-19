package com.alarmup.app.system.notification

import android.app.*
import android.content.*
import androidx.core.net.toUri
import androidx.core.app.NotificationCompat
import com.alarmup.app.R
import com.alarmup.app.domain.gateway.PermissionChecker
import com.alarmup.app.domain.model.ActiveAlarm
import com.alarmup.app.system.permission.PermissionManager.Companion.CHANNEL
import com.alarmup.app.system.scheduler.AlarmPendingIntentFactory
import com.alarmup.app.system.service.AlarmService
import com.alarmup.app.ui.screens.activealarm.AlarmActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class AlarmNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val permissions: PermissionChecker,
    private val factory: AlarmPendingIntentFactory,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    private fun base(): NotificationCompat.Builder {
        manager.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.active_alarm),
            NotificationManager.IMPORTANCE_HIGH).apply { setSound(null, null); enableVibration(false) })
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentTitle(context.getString(R.string.active_alarm))
            .setContentIntent(factory.show())
    }

    fun foreground(session: ActiveAlarm?): Notification {
        val builder = base().setOngoing(true)
        if (session != null) {
            val key = session.trigger.key
            val uri = "alarmapp://session/$key".toUri()
            val open = PendingIntent.getActivity(context, 0,
                Intent(context, AlarmActivity::class.java).setData(uri)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE)
            val stop = PendingIntent.getService(context, 0, Intent(context, AlarmService::class.java)
                .setData(uri).putExtra(STOP_KEY, key), PendingIntent.FLAG_IMMUTABLE)
            builder.setContentText(session.label).setContentIntent(open)
                .addAction(R.drawable.ic_alarm_notification, context.getString(R.string.stop), stop)
            if (permissions.canPostNotifications() && permissions.canUseFullScreenIntent())
                builder.setFullScreenIntent(open, true)
        }
        return builder.build()
    }

    fun failure() {
        if (permissions.canPostNotifications()) try {
            manager.notify(2, base().setContentText(context.getString(R.string.alarm_failure)).setAutoCancel(true).build())
        } catch (_: SecurityException) { /* Permission revoked during delivery. */ }
    }

    companion object { const val STOP_KEY = "stop_session" }
}

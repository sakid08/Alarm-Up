package com.alarmup.app.system.permission

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.alarmup.app.domain.gateway.PermissionChecker
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class PermissionManager @Inject constructor(@ApplicationContext private val context: Context) : PermissionChecker {
    private val notifications = context.getSystemService(NotificationManager::class.java)
    override fun canScheduleExactAlarms() = Build.VERSION.SDK_INT < 31 ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    override fun canPostNotifications() = notifications.areNotificationsEnabled() &&
        notifications.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    override fun canUseFullScreenIntent() = Build.VERSION.SDK_INT < 34 || notifications.canUseFullScreenIntent()

    companion object { const val CHANNEL = "active_alarms" }
}

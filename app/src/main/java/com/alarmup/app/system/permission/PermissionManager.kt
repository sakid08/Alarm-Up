package com.alarmup.app.system.permission

import android.Manifest
import android.app.ActivityManager
import android.content.ComponentName
import android.content.pm.PackageManager
import com.alarmup.app.domain.gateway.AudioFocus
import com.alarmup.app.domain.gateway.PermissionInspector
import com.alarmup.app.domain.model.*
import com.alarmup.app.system.service.AlarmService
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.alarmup.app.domain.gateway.PermissionChecker
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class PermissionManager @Inject constructor(@ApplicationContext private val context: Context,
    private val audio: javax.inject.Provider<AudioFocus>,
) : PermissionChecker, PermissionInspector {
    private val notifications = context.getSystemService(NotificationManager::class.java)
    override fun canScheduleExactAlarms() = Build.VERSION.SDK_INT < 31 ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    override fun canPostNotifications() = notifications.areNotificationsEnabled() &&
        notifications.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    override fun canUseFullScreenIntent() = Build.VERSION.SDK_INT < 34 || notifications.canUseFullScreenIntent()

    override fun inspect(): PermissionFacts {
        val pm = context.packageManager
        val required = buildList {
            add(Manifest.permission.RECEIVE_BOOT_COMPLETED)
            add(Manifest.permission.VIBRATE)
            add(Manifest.permission.WAKE_LOCK)
            if (Build.VERSION.SDK_INT >= 28) add(Manifest.permission.FOREGROUND_SERVICE)
            if (Build.VERSION.SDK_INT >= 34) add(Manifest.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK)
        }
        val declared = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty().toSet().containsAll(required)
        val service = runCatching {
            pm.getServiceInfo(ComponentName(context, AlarmService::class.java), 0).enabled
        }.getOrDefault(false)
        val runtime = Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        val restricted = if (Build.VERSION.SDK_INT >= 28) context.getSystemService(ActivityManager::class.java)
            .isBackgroundRestricted else null
        val enabled = notifications.areNotificationsEnabled()
        val blocked = enabled && notifications.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE
        return PermissionFacts(Build.VERSION.SDK_INT, Access(canScheduleExactAlarms(), runtime && enabled && !blocked,
            canUseFullScreenIntent()), runtime, blocked,
            restricted, declared, service && declared && required.all {
                context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
            }, audio.get().muted())
    }

    companion object { const val CHANNEL = "active_alarms" }
}

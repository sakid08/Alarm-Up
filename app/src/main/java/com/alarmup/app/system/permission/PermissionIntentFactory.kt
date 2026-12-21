package com.alarmup.app.system.permission

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri
import com.alarmup.app.domain.model.PermissionAction
import com.alarmup.app.domain.model.PermissionAction.*
import javax.inject.Inject

class PermissionIntentFactory @Inject constructor() {
    fun options(action: PermissionAction, pkg: String): List<Intent> {
        val uri = "package:$pkg".toUri()
        val app = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)
        val notifications = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
        val preferred = when (action) {
            EXACT -> if (Build.VERSION.SDK_INT in 31..32) Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, uri) else null
            FULL -> if (Build.VERSION.SDK_INT >= 34) Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, uri) else null
            CHANNEL -> Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                .putExtra(Settings.EXTRA_CHANNEL_ID, PermissionManager.CHANNEL)
            SOUND -> Intent(Settings.ACTION_SOUND_SETTINGS)
            else -> null
        }
        return listOfNotNull(preferred, notifications.takeIf { action in listOf(CHANNEL, NOTICE_SETTINGS, REQUEST_NOTICE) }, app)
    }
}

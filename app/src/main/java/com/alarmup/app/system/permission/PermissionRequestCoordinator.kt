package com.alarmup.app.system.permission

import android.Manifest
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.alarmup.app.domain.model.PermissionAction

class PermissionRequestCoordinator(
    private val host: ComponentActivity,
    private val factory: PermissionIntentFactory,
    private val finish: (Boolean) -> Unit,
) {
    private val settings = host.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { finish(true) }
    private val notification = host.registerForActivityResult(ActivityResultContracts.RequestPermission()) { finish(true) }

    fun launch(action: PermissionAction) {
        if (action == PermissionAction.REQUEST_NOTICE && Build.VERSION.SDK_INT >= 33 &&
            runCatching { notification.launch(Manifest.permission.POST_NOTIFICATIONS) }.isSuccess) return
        for (intent in factory.options(action, host.packageName)) {
            if (runCatching { settings.launch(intent) }.isSuccess) return
        }
        finish(false)
    }
}

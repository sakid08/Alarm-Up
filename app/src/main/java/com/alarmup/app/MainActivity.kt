package com.alarmup.app

import android.os.Bundle
import androidx.compose.runtime.LaunchedEffect
import com.alarmup.app.system.permission.PermissionIntentFactory
import com.alarmup.app.system.permission.PermissionRequestCoordinator
import com.alarmup.app.ui.components.PermissionExplanationDialog
import com.alarmup.app.ui.screens.permissions.PermissionsViewModel
import javax.inject.Inject
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alarmup.app.ui.navigation.AlarmUpNavHost
import com.alarmup.app.ui.screens.activealarm.ActiveAlarmScreen
import com.alarmup.app.ui.screens.home.HomeViewModel
import com.alarmup.app.ui.theme.AlarmUpTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var factory: PermissionIntentFactory
    private val permissions by viewModels<PermissionsViewModel>()
    private val home by viewModels<HomeViewModel>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val coordinator = PermissionRequestCoordinator(this, factory, permissions::returned)
        enableEdgeToEdge()
        setContent {
            AlarmUpTheme {
                val current = home.active.collectAsStateWithLifecycle().value
                val report = permissions.report.collectAsStateWithLifecycle().value
                LaunchedEffect(report) { home.refresh(report?.facts) }
                if (current == null) {
                    AlarmUpNavHost()
                    permissions.prompt.collectAsStateWithLifecycle().value?.let { prompt ->
                        PermissionExplanationDialog(prompt, { permissions.request(coordinator::launch) },
                            permissions::proceed, permissions::dismiss)
                    }
                }
                else ActiveAlarmScreen(current, home.state.collectAsStateWithLifecycle().value.zone, { home.snooze(current) }) { home.stop(current) }
            }
        }
    }
    override fun onResume() {
        super.onResume()
        permissions.refresh()
        home.refresh(permissions.report.value?.facts)
    }
}

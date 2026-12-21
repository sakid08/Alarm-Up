package com.alarmup.app

import android.os.Bundle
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
    private val home by viewModels<HomeViewModel>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AlarmUpTheme {
                val current = home.active.collectAsStateWithLifecycle().value
                if (current == null) AlarmUpNavHost()
                else ActiveAlarmScreen(current, home.state.collectAsStateWithLifecycle().value.zone, { home.snooze(current) }) { home.stop(current) }
            }
        }
    }
    override fun onResume() {
        super.onResume()
        home.refresh()
    }
}

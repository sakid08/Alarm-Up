package com.alarmup.app.ui.navigation

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.alarmup.app.R
import com.alarmup.app.ui.components.AppPager
import com.alarmup.app.ui.screens.appearance.AppearanceScreen
import com.alarmup.app.ui.screens.backup.BackupScreen
import com.alarmup.app.ui.screens.history.HistoryScreen
import com.alarmup.app.ui.screens.home.HomeScreen
import com.alarmup.app.ui.screens.permissions.PermissionsScreen
import com.alarmup.app.ui.screens.settings.AlarmDefaultsScreen
import com.alarmup.app.ui.screens.settings.SettingsScreen
import com.alarmup.app.ui.screens.sounds.SoundsScreen
import com.alarmup.app.ui.screens.vibration.VibrationIntensityScreen
import com.alarmup.app.ui.screens.vibration.VibrationScreen
import com.alarmup.app.ui.theme.*

@Composable
fun AlarmUpNavHost() {
    val nav = rememberNavController()
    Surface(Modifier.fillMaxSize()) {
        NavHost(nav, startDestination = "tabs", modifier = Modifier.safeDrawingPadding()) {
            composable("tabs") {
                AppPager { page, visible -> Page(page, visible) { nav.navigate(it.name) { launchSingleTop = true } } }
            }
            AppDestination.settings.forEach { page ->
                composable(page.name) {
                    Column {
                        IconButton(onClick = { nav.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                        }
                        Page(page) {}
                    }
                }
            }
        }
    }
}

@Composable
private fun Page(page: AppDestination, visible: Boolean = true, open: (AppDestination) -> Unit) {
    when (page) {
        AppDestination.Home -> HomeScreen { open(AppDestination.Permissions) }
        AppDestination.Sounds -> if (visible) SoundsScreen()
        AppDestination.Vibration -> VibrationScreen()
        AppDestination.History -> HistoryScreen()
        AppDestination.Settings -> SettingsScreen(onOpen = open)
        AppDestination.AlarmDefaults -> AlarmDefaultsScreen()
        AppDestination.VibrationIntensity -> VibrationIntensityScreen()
        AppDestination.Appearance -> AppearanceScreen()
        AppDestination.Permissions -> PermissionsScreen()
        AppDestination.Backup -> BackupScreen()
    }
}

@AppPreviews
@Composable
private fun PreviewNavigation() {
    AlarmUpTheme { AlarmUpNavHost() }
}

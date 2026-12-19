package com.alarmup.app.ui.screens.settings

import androidx.compose.runtime.Composable
import com.alarmup.app.ui.components.*
import com.alarmup.app.ui.navigation.AppDestination
import com.alarmup.app.ui.theme.AppPreviews

@Composable
fun AlarmDefaultsScreen(state: ScreenState = ScreenState.Empty) {
    EmptyState(AppDestination.AlarmDefaults, state)
}

@AppPreviews
@Composable
private fun PreviewAlarmDefaults() {
    ScreenPreview { AlarmDefaultsScreen(it) }
}

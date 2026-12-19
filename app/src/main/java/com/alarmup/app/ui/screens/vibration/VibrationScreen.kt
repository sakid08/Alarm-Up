package com.alarmup.app.ui.screens.vibration

import androidx.compose.runtime.Composable
import com.alarmup.app.ui.components.*
import com.alarmup.app.ui.navigation.AppDestination
import com.alarmup.app.ui.theme.AppPreviews

@Composable
fun VibrationScreen(state: ScreenState = ScreenState.Empty) {
    EmptyState(AppDestination.Vibration, state)
}

@AppPreviews
@Composable
private fun PreviewVibration() {
    ScreenPreview { VibrationScreen(it) }
}

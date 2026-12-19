package com.alarmup.app.ui.screens.sounds

import androidx.compose.runtime.Composable
import com.alarmup.app.ui.components.*
import com.alarmup.app.ui.navigation.AppDestination
import com.alarmup.app.ui.theme.AppPreviews

@Composable
fun SoundsScreen(state: ScreenState = ScreenState.Empty) {
    EmptyState(AppDestination.Sounds, state)
}

@AppPreviews
@Composable
private fun PreviewSounds() {
    ScreenPreview { SoundsScreen(it) }
}

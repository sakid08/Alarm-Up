package com.alarmup.app.ui.screens.appearance

import androidx.compose.runtime.Composable
import com.alarmup.app.ui.components.*
import com.alarmup.app.ui.navigation.AppDestination
import com.alarmup.app.ui.theme.AppPreviews

@Composable
fun AppearanceScreen(state: ScreenState = ScreenState.Empty) {
    EmptyState(AppDestination.Appearance, state)
}

@AppPreviews
@Composable
private fun PreviewAppearance() {
    ScreenPreview { AppearanceScreen(it) }
}

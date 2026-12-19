package com.alarmup.app.ui.screens.permissions

import androidx.compose.runtime.Composable
import com.alarmup.app.ui.components.*
import com.alarmup.app.ui.navigation.AppDestination
import com.alarmup.app.ui.theme.AppPreviews

@Composable
fun PermissionsScreen(state: ScreenState = ScreenState.Empty) {
    EmptyState(AppDestination.Permissions, state)
}

@AppPreviews
@Composable
private fun PreviewPermissions() {
    ScreenPreview { PermissionsScreen(it) }
}

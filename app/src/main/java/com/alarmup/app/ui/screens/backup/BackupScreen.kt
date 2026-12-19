package com.alarmup.app.ui.screens.backup

import androidx.compose.runtime.Composable
import com.alarmup.app.ui.components.*
import com.alarmup.app.ui.navigation.AppDestination
import com.alarmup.app.ui.theme.AppPreviews

@Composable
fun BackupScreen(state: ScreenState = ScreenState.Empty) {
    EmptyState(AppDestination.Backup, state)
}

@AppPreviews
@Composable
private fun PreviewBackup() {
    ScreenPreview { BackupScreen(it) }
}

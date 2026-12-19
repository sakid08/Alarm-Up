package com.alarmup.app.ui.screens.history

import androidx.compose.runtime.Composable
import com.alarmup.app.ui.components.*
import com.alarmup.app.ui.navigation.AppDestination
import com.alarmup.app.ui.theme.AppPreviews

@Composable
fun HistoryScreen(state: ScreenState = ScreenState.Empty) {
    EmptyState(AppDestination.History, state)
}

@AppPreviews
@Composable
private fun PreviewHistory() {
    ScreenPreview { HistoryScreen(it) }
}

package com.alarmup.app.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.alarmup.app.ui.components.*
import com.alarmup.app.ui.navigation.AppDestination
import com.alarmup.app.ui.theme.AppPreviews
import com.alarmup.app.ui.theme.Space

@Composable
fun SettingsScreen(state: ScreenState = ScreenState.Empty, onOpen: (AppDestination) -> Unit) {
    if (state != ScreenState.Empty) {
        EmptyState(AppDestination.Settings, state)
        return
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(Space.normal),
        verticalArrangement = Arrangement.spacedBy(Space.small)) {
        AppDestination.settings.forEach { page ->
            SettingRow(page) { onOpen(page) }
        }
    }
}

@AppPreviews
@Composable
private fun PreviewSettings() {
    ScreenPreview { SettingsScreen(it) {} }
}

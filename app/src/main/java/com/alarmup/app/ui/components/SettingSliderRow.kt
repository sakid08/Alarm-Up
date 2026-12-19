package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.alarmup.app.ui.theme.*

@Composable
fun SettingSliderRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Text(label)
        val state = rememberSliderState(value)
        LaunchedEffect(value) { state.value = value }
        Slider(state, onChange, Modifier.semantics { contentDescription = label })
    }
}

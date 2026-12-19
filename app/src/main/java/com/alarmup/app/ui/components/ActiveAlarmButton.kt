package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.alarmup.app.ui.theme.*
@Composable
fun ActiveAlarmButton(label: String, stop: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Button(onClick, modifier = Modifier.fillMaxWidth().heightIn(min = if (stop) Size.stop else Size.active),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (stop) colors.primary else colors.secondaryContainer,
            contentColor = if (stop) colors.onPrimary else colors.onSecondaryContainer,
        )) {
        Text(label, style = MaterialTheme.typography.titleLarge)
    }
}

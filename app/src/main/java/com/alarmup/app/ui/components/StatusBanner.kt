package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.alarmup.app.ui.theme.*

@Composable
fun StatusBanner(message: String) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.errorContainer) {
        Row(Modifier.padding(Space.normal), horizontalArrangement = Arrangement.spacedBy(Space.small)) {
            Icon(Icons.Default.Warning, null)
            Text(message)
        }
    }
}

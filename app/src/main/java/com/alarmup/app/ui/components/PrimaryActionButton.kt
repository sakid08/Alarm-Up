package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.alarmup.app.ui.theme.*
@Composable
fun PrimaryActionButton(label: String, onClick: () -> Unit) {
    Button(onClick, modifier = Modifier.heightIn(min = Size.touch)) { Text(label) }
}

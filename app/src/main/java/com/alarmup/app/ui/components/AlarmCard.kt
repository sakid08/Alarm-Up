package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.alarmup.app.R
import com.alarmup.app.ui.theme.*
@Composable
fun AlarmCard(
    time: String,
    label: String,
    schedule: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    details: @Composable ColumnScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onEdit, shape = MaterialTheme.shapes.large,
        color = if (enabled) colors.primaryContainer else colors.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(Size.cardPadding)) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(time, style = ClockStyle)
                Switch(checked = enabled, onCheckedChange = onToggle,
                    modifier = Modifier.align(Alignment.CenterVertically).semantics { contentDescription = "$label $time" })
            }
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(schedule)
            Text(stringResource(if (enabled) R.string.enabled else R.string.disabled))
            details()
        }
    }
}

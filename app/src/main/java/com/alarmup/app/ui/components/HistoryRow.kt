package com.alarmup.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.alarmup.app.ui.theme.*

@Composable
fun HistoryRow(@DrawableRes icon: Int, event: String, name: String, time: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = Space.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.medium)) {
        Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(event, style = MaterialTheme.typography.titleMedium)
            Text(name)
        }
        Text(time, style = MaterialTheme.typography.labelLarge)
    }
}

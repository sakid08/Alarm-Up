package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.alarmup.app.R
import com.alarmup.app.ui.theme.*

@Composable
fun PatternRow(title: String, segments: List<Pair<Long, Long>>, description: String, onTest: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.small)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            PatternTimeline(segments, description)
        }
        IconButton(onClick = onTest) { Icon(Icons.Default.PlayArrow, stringResource(R.string.try_pattern)) }
    }
}

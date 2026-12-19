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
fun PatternTimeline(segments: List<Pair<Long, Long>>, description: String) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().height(Size.icon).semantics { contentDescription = description }) {
        segments.forEach { (pulse, pause) ->
            if (pulse > 0) Spacer(Modifier.fillMaxHeight().weight(pulse.toFloat()).background(colors.primary, Size.pill))
            if (pause > 0) Spacer(Modifier.weight(pause.toFloat()))
        }
    }
}

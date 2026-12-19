package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.alarmup.app.R
import com.alarmup.app.ui.theme.*

@Composable
fun DayChipRow(selected: Set<Int>, onToggle: (Int) -> Unit) {
    val days = stringArrayResource(R.array.weekdays)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.tiny)) {
        stringArrayResource(R.array.day_letters).forEachIndexed { index, letter ->
            FilterChip(
                selected = index in selected,
                onClick = { onToggle(index) },
                label = { Text(letter) },
                modifier = Modifier.sizeIn(minWidth = Size.touch, minHeight = Size.touch)
                    .semantics { contentDescription = days[index] },
            )
        }
    }
}

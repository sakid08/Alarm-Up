package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import com.alarmup.app.domain.model.Accent
import com.alarmup.app.R
import com.alarmup.app.ui.theme.*

@Composable
fun AccentPalettePicker(dark: Boolean, selected: Accent, onSelect: (Accent) -> Unit) {
    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Space.small),
        verticalArrangement = Arrangement.spacedBy(Space.small)) {
        Accent.entries.forEach { accent ->
            val colors = alarmColors(dark, accent)
            val label = stringResource(when (accent) {
                Accent.BLUE -> R.string.blue
                Accent.PURPLE -> R.string.purple
                Accent.LIME -> R.string.lime
                Accent.TEAL -> R.string.teal
                Accent.ORANGE -> R.string.orange
                Accent.PINK -> R.string.pink
                Accent.RED -> R.string.red
                Accent.INDIGO -> R.string.indigo
            })
            Box(Modifier.size(Size.touch).background(colors.primary, Size.pill)
                .selectable(selected == accent, role = Role.RadioButton) { onSelect(accent) }
                .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
                if (accent == selected) Icon(Icons.Default.Check, null, tint = colors.onPrimary)
            }
        }
    }
}

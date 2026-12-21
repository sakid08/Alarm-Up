package com.alarmup.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.alarmup.app.domain.model.Accent
import com.alarmup.app.R
import com.alarmup.app.ui.navigation.AppDestination
import com.alarmup.app.ui.theme.*

@AppPreviews
@Composable
private fun CardPreviews() {
    PreviewColumn {
        val time = stringResource(R.string.preview_time)
        val title = stringResource(R.string.preview_label)
        val days = stringResource(R.string.preview_days)
        AlarmCard(time, title, days, true, {}, {})
        AlarmCard(time, title, days, false, {}, {})
        AlarmCard(time, title, days, true, {}, {}) {
            Text(stringResource(R.string.skip))
            TextButton(onClick = {}) { Text(stringResource(R.string.undo)) }
        }
        AlarmCard(time, title, days, true, {}, {}) {
            Text(stringResource(R.string.snoozed, time))
            TextButton(onClick = {}) { Text(stringResource(R.string.cancel)) }
        }
        AlarmCard(time, title, days, true, {}, {}) {
            StatusBanner(stringResource(R.string.example_warning))
        }
    }
}

@AppPreviews
@Composable
private fun SheetPreview() {
    PreviewColumn {
        AlarmEditContent({}, {}, basic = {
            Text(stringResource(R.string.preview_time), style = ClockStyle)
            OutlinedTextField(stringResource(R.string.preview_label), {},
                label = { Text(stringResource(R.string.label)) })
            DayChipRow(setOf(0, 1, 2, 3, 4)) {}
            SettingSwitchRow(stringResource(R.string.vibrate), true) {}
            SettingSwitchRow(stringResource(R.string.snooze), false) {}
        }, advanced = {
            SettingSliderRow(stringResource(R.string.volume), 0.7f) {}
        })
    }
}

@AppPreviews
@Composable
private fun LibraryPreview() {
    PreviewColumn {
        SettingRow(AppDestination.Appearance) {}
        SoundRow(stringResource(R.string.preview_sound), stringResource(R.string.preview_length), {}, {}, true, {}, {})
        PatternRow(stringResource(R.string.preview_pattern), listOf(100L to 20L, 70L to 25L, 90L to 10L),
            stringResource(R.string.pattern)) {}
        HistoryRow(R.drawable.ic_history, stringResource(R.string.preview_event),
            stringResource(R.string.preview_label), stringResource(R.string.preview_time))
        SettingSliderRow(stringResource(R.string.volume), 0.7f) {}
        AccentPalettePicker(isSystemInDarkTheme(), Accent.LIME) {}
        PrimaryActionButton(stringResource(R.string.add)) {}
        ActiveAlarmButton(stringResource(R.string.snooze), false) {}
        ActiveAlarmButton(stringResource(R.string.stop), true) {}
    }
}

@Composable
private fun PreviewColumn(content: @Composable ColumnScope.() -> Unit) {
    val dark = isSystemInDarkTheme()
    AlarmUpTheme(dark, if (dark) Accent.PURPLE else Accent.LIME) {
        Surface {
            Column(Modifier.padding(Space.normal), verticalArrangement = Arrangement.spacedBy(Space.medium),
                content = content)
        }
    }
}

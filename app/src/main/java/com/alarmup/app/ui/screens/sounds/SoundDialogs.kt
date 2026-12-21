package com.alarmup.app.ui.screens.sounds

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.alarmup.app.R
import com.alarmup.app.domain.model.*
import com.alarmup.app.ui.theme.Space

internal val SoundError.message: Int get() = when (this) {
    SoundError.ACCESS -> R.string.sound_access
    SoundError.READ -> R.string.sound_read
    SoundError.EMPTY -> R.string.sound_empty
    SoundError.LARGE -> R.string.sound_large
    SoundError.FORMAT -> R.string.sound_format
    SoundError.VIDEO -> R.string.sound_video
    SoundError.INCOMPATIBLE -> R.string.sound_incompatible
    SoundError.DURATION -> R.string.sound_duration
    SoundError.PREPARE -> R.string.sound_prepare
    SoundError.TIMEOUT -> R.string.sound_timeout
    SoundError.SPACE -> R.string.sound_space
    SoundError.STORAGE -> R.string.sound_storage
    SoundError.DATABASE -> R.string.sound_database
    SoundError.NAME -> R.string.sound_name_error
    SoundError.MISSING -> R.string.sound_missing
}

@Composable
internal fun SoundEditDialog(sound: Sound, deleting: Boolean, close: () -> Unit, confirm: (String) -> Unit) {
    var value by rememberSaveable(sound.id) { mutableStateOf(sound.name) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(if (deleting) R.string.sound_delete else R.string.sound_rename)) },
        text = {
            if (deleting) Text(stringResource(R.string.sound_confirm, sound.name, sound.format, sound.id))
            else OutlinedTextField(value, { value = it }, singleLine = true,
                label = { Text(stringResource(R.string.sound_name)) },
                supportingText = { Text(stringResource(R.string.sound_hint)) })
        },
        confirmButton = {
            TextButton({ confirm(value) }) { Text(stringResource(if (deleting) R.string.sound_delete else R.string.save)) }
        },
        dismissButton = { TextButton(close) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
internal fun SoundResult(progress: ImportProgress, cancelled: Boolean, close: () -> Unit) {
    AlertDialog(onDismissRequest = close,
        title = { Text(stringResource(if (cancelled) R.string.sound_cancelled else R.string.sound_result)) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(Space.small)) {
                item { Text(stringResource(R.string.sound_summary, progress.accepted, progress.issues.size,
                    progress.total - progress.processed)) }
                items(progress.issues) {
                    Text(stringResource(R.string.sound_issue, it.name, stringResource(it.reason.message)))
                }
            }
        },
        confirmButton = { TextButton(close) { Text(stringResource(R.string.accept)) } })
}

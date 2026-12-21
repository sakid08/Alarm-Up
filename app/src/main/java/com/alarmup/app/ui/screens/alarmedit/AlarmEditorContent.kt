package com.alarmup.app.ui.screens.alarmedit

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alarmup.app.R
import com.alarmup.app.domain.model.*
import com.alarmup.app.ui.components.*
import com.alarmup.app.ui.theme.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.alarmup.app.ui.screens.home.Editor
import java.time.*

private enum class Panel { TIME, DATE, DELETE, DISCARD, MENU }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorContent(
    editor: Editor, expired: Boolean, onChange: (AlarmDraft) -> Unit, onDismiss: () -> Unit,
    onSave: () -> Unit, onDelete: (Alarm) -> Unit, onDuplicate: (Alarm) -> Unit, muted: Boolean = false,
) {
    val draft = editor.draft
    val original = editor.original
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    val dismiss: () -> Unit = {
        if (draft != editor.initial) panel = Panel.DISCARD else onDismiss()
    }
    AlarmEditSheet(dismiss, onSave, basic = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(if (original == null) R.string.add else R.string.edit_alarm),
                Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            if (original != null) Box {
                IconButton(onClick = { panel = Panel.MENU }) {
                    Icon(Icons.Default.MoreVert, stringResource(R.string.more))
                }
                DropdownMenu(expanded = panel == Panel.MENU, onDismissRequest = { panel = null }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.duplicate)) },
                        onClick = { panel = null; onDuplicate(original) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.delete_alarm)) },
                        onClick = { panel = Panel.DELETE })
                }
            }
        }
        if (muted) StatusBanner(stringResource(R.string.muted_alarm))
        TextButton(onClick = { panel = Panel.TIME }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(draft.time.toString(), style = ClockStyle)
        }
        OutlinedTextField(draft.label, { onChange(draft.copy(label = it)) }, Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.label)) }, singleLine = true)
        DayChipRow((0..6).filter { draft.days and (1 shl it) != 0 }.toSet()) {
            onChange(draft.copy(days = draft.days xor (1 shl it), date = null))
        }
        FlowRow {
            OutlinedButton(onClick = { panel = Panel.DATE }) {
                Text(draft.date?.toString() ?: stringResource(R.string.choose_date))
            }
            if (draft.date != null) TextButton(onClick = { onChange(draft.copy(date = null)) }) {
                Text(stringResource(R.string.clear_date))
            }
        }
        if (expired) StatusBanner(stringResource(R.string.expired))
    })
    val accept = stringResource(R.string.accept)
    val cancel = stringResource(R.string.cancel)
    when (panel) {
        Panel.TIME -> {
            val picker = rememberTimePickerState(draft.time.hour, draft.time.minute, true)
            var keyboard by rememberSaveable { mutableStateOf(false) }
            Dialog(onDismissRequest = { panel = null }) {
                Surface(shape = MaterialTheme.shapes.large) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(Space.normal),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.select_time), style = MaterialTheme.typography.titleMedium)
                        if (keyboard) TimeInput(picker) else TimePicker(picker)
                        TextButton(onClick = { keyboard = !keyboard }) { Text(stringResource(R.string.switch_input)) }
                        FlowRow {
                            TextButton(onClick = { panel = null }) { Text(cancel) }
                            TextButton(onClick = {
                                onChange(draft.copy(time = LocalTime.of(picker.hour, picker.minute)))
                                panel = null
                            }) { Text(accept) }
                        }
                    }
                }
            }
        }
        Panel.DATE -> {
            val picker = rememberDatePickerState(initialSelectedDateMillis =
                draft.date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli())
            DatePickerDialog(onDismissRequest = { panel = null }, confirmButton = {
                TextButton(enabled = picker.selectedDateMillis != null, onClick = {
                    val date = Instant.ofEpochMilli(requireNotNull(picker.selectedDateMillis))
                        .atZone(ZoneOffset.UTC).toLocalDate()
                    onChange(draft.copy(date = date, days = 0))
                    panel = null
                }) { Text(accept) }
            }, dismissButton = { TextButton(onClick = { panel = null }) { Text(cancel) } }) {
                DatePicker(state = picker)
            }
        }
        Panel.DELETE, Panel.DISCARD -> {
            val deleting = panel == Panel.DELETE
            AlertDialog(onDismissRequest = { panel = null },
                title = { Text(stringResource(if (deleting) R.string.delete_confirm else R.string.discard_confirm)) },
                confirmButton = {
                    TextButton(onClick = {
                        panel = null
                        if (deleting && original != null) onDelete(original) else onDismiss()
                    }) { Text(stringResource(if (deleting) R.string.delete_alarm else R.string.discard)) }
                }, dismissButton = { TextButton(onClick = { panel = null }) { Text(cancel) } })
        }
        else -> Unit
    }
}

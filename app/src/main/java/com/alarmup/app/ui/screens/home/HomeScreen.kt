package com.alarmup.app.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alarmup.app.R
import com.alarmup.app.domain.model.*
import com.alarmup.app.ui.components.*
import com.alarmup.app.ui.theme.*
import android.Manifest
import android.content.Intent
import androidx.core.net.toUri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.compose.LocalActivity
import androidx.activity.ComponentActivity
import com.alarmup.app.ui.screens.alarmedit.AlarmEditorContent
import java.time.*
import java.time.format.DateTimeFormatter

private enum class Prompt { EXACT, NOTICE, FULL }

@Composable
fun HomeScreen() {
    if (LocalInspectionMode.current) {
        AlarmList(HomeState(alarms = emptyList()), emptySet(), Modifier, {}, {}, {}, {})
        return
    }
    val vm: HomeViewModel = viewModel(viewModelStoreOwner = LocalActivity.current as ComponentActivity)
    val state by vm.state.collectAsStateWithLifecycle()
    val blocked by vm.blocked.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var prompt by rememberSaveable { mutableStateOf<Prompt?>(null) }
    val exact = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.resumeAction() }
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.resumeAction() }
    fun settings(action: String) {
        try {
            exact.launch(Intent(action, "package:${context.packageName}".toUri()))
        } catch (_: android.content.ActivityNotFoundException) {
            exact.launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
        }
    }
    fun request(action: () -> Unit) {
        val next = when {
            !state.access.exact -> Prompt.EXACT
            Build.VERSION.SDK_INT >= 33 && !state.access.notifications && !vm.notificationExplained -> Prompt.NOTICE
            else -> null
        }
        if (next == null) action() else {
            vm.defer(action)
            prompt = next
        }
    }
    val snack = remember { SnackbarHostState() }
    val warning by vm.playbackWarning.collectAsStateWithLifecycle()
    val audioWarning = stringResource(R.string.audio_error)
    LaunchedEffect(warning) {
        if (warning) {
            snack.showSnackbar(audioWarning)
            vm.acknowledgePlaybackWarning()
        }
    }
    val message = when (state.result) {
        ChangeResult.STALE -> stringResource(R.string.stale)
        ChangeResult.BLOCKED -> stringResource(if (state.alarms.orEmpty().any { it.enabled })
            R.string.exact_missing else R.string.saved_off)
        ChangeResult.FAILED -> stringResource(R.string.problem)
        else -> null
    }
    LaunchedEffect(message) {
        if (message != null) {
            snack.showSnackbar(message)
            vm.acknowledge()
        }
    }
    Scaffold(snackbarHost = { SnackbarHost(snack) }, contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            FloatingActionButton(onClick = { vm.edit(null) }) {
                Icon(Icons.Default.Add, stringResource(R.string.add))
            }
        }) { padding ->
        AlarmList(state, blocked, Modifier.padding(padding), vm::edit, { alarm ->
            if (alarm.enabled) vm.toggle(alarm) else request { vm.toggle(alarm) }
        }, vm::refresh, cancel = vm::cancel, permissions = { kind ->
            when (kind) {
                Prompt.NOTICE -> settings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                else -> prompt = kind
            }
        })
    }
    state.editor?.let { editor ->
        AlarmEditorContent(editor, state.result == ChangeResult.EXPIRED, vm::draft, vm::dismiss,
            onSave = { if (editor.original == null) request(vm::save) else vm.save() },
            onDelete = vm::remove, onDuplicate = vm::duplicate, muted = state.muted)
    }
    prompt?.let { current ->
        fun complete(accepted: Boolean) {
            prompt = null
            if (current == Prompt.NOTICE) vm.notificationExplained = true
            when {
                !accepted -> vm.resumeAction()
                current == Prompt.NOTICE && Build.VERSION.SDK_INT >= 33 -> notify.launch(Manifest.permission.POST_NOTIFICATIONS)
                current == Prompt.EXACT && Build.VERSION.SDK_INT >= 31 -> settings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                current == Prompt.FULL && Build.VERSION.SDK_INT >= 34 -> settings(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                else -> vm.resumeAction()
            }
        }
        AlertDialog(onDismissRequest = { complete(false) },
            text = { Text(stringResource(when (current) {
                Prompt.EXACT -> R.string.exact_explain
                Prompt.NOTICE -> R.string.notice_explain
                Prompt.FULL -> R.string.full_missing
            })) },
            confirmButton = { TextButton(onClick = { complete(true) }) { Text(stringResource(R.string.proceed)) } },
            dismissButton = { TextButton(onClick = { complete(false) }) { Text(stringResource(R.string.later)) } })
    }
}

@Composable
private fun AlarmList(
    state: HomeState, blocked: Set<Long>, modifier: Modifier, edit: (Alarm?) -> Unit, toggle: (Alarm) -> Unit,
    retry: () -> Unit, permissions: (Prompt) -> Unit = {}, cancel: (AlarmTrigger) -> Unit = {},
) {
    val rows = state.alarms
    val days = stringArrayResource(R.array.weekdays)
    val unavailable = !state.access.exact
    val first = rows?.filter { !unavailable && it.id !in blocked }
        ?.flatMap { listOfNotNull(it.next, it.snoozeUntil) }?.minOrNull()
    BoxWithConstraints(modifier.fillMaxSize()) {
        val columns = if (maxWidth >= Size.wide || maxWidth > maxHeight && maxWidth >= Size.landscape) 2 else 1
        LazyVerticalGrid(GridCells.Fixed(columns), contentPadding = PaddingValues(
            start = Space.normal, end = Space.normal, top = Space.normal, bottom = Size.illustration),
            verticalArrangement = Arrangement.spacedBy(Space.medium),
            horizontalArrangement = Arrangement.spacedBy(Space.medium)) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.small)) {
                    if (state.muted) StatusBanner(stringResource(R.string.muted_alarm))
                    when {
                        state.error -> {
                            StatusBanner(stringResource(R.string.error))
                            PrimaryActionButton(stringResource(R.string.retry), retry)
                        }
                        rows == null -> Text(stringResource(R.string.loading))
                        rows.isEmpty() -> PrimaryActionButton(stringResource(R.string.no_alarms)) { edit(null) }
                        else -> {
                            if (first != null) {
                                Text(stringResource(R.string.next_alarm), style = MaterialTheme.typography.titleMedium)
                                OccurrenceText(first, state)
                            } else Text(stringResource(R.string.no_next), style = MaterialTheme.typography.titleLarge)
                            val missing = when {
                                unavailable -> Prompt.EXACT
                                !state.access.notifications -> Prompt.NOTICE
                                !state.access.fullScreen -> Prompt.FULL
                                else -> null
                            }
                            if (missing != null) {
                                StatusBanner(stringResource(when (missing) {
                                    Prompt.EXACT -> R.string.exact_missing
                                    Prompt.NOTICE -> R.string.notice_missing
                                    Prompt.FULL -> R.string.full_missing
                                }))
                                OutlinedButton(onClick = { permissions(missing) }) { Text(stringResource(R.string.settings)) }
                            }
                            if (blocked.isNotEmpty() && !unavailable)
                                OutlinedButton(onClick = retry) { Text(stringResource(R.string.retry)) }
                        }
                    }
                }
            }
            items(rows.orEmpty(), key = { it.id }) { alarm ->
                val d = alarm.draft
                val schedule = when {
                    d.days != 0 -> days.filterIndexed { i, _ -> d.days and (1 shl i) != 0 }.joinToString(" · ")
                    d.date != null -> d.date.toString()
                    else -> stringResource(R.string.once)
                }
                AlarmCard(d.time.toString(), d.label, schedule, alarm.enabled,
                    { toggle(alarm) }, { edit(alarm) }) {
                    alarm.snooze()?.let { pending ->
                        Text(stringResource(R.string.snoozed, Instant.ofEpochMilli(pending.at).atZone(state.zone)
                            .format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))))
                        if (!alarm.enabled && (unavailable || alarm.id in blocked)) StatusBanner(stringResource(R.string.blocked))
                        OutlinedButton(onClick = { cancel(pending) }) { Text(stringResource(R.string.cancel_pending)) }
                    }
                    when {
                        !alarm.enabled -> Unit
                        unavailable -> StatusBanner(stringResource(R.string.blocked))
                        alarm.id in blocked -> StatusBanner(stringResource(R.string.unscheduled))
                        alarm.next != null -> OccurrenceText(alarm.next, state)
                    }
                }
            }
        }
    }
}

@Composable
private fun OccurrenceText(at: Long, state: HomeState) {
    val next = Instant.ofEpochMilli(at).atZone(state.zone)
    val today = state.now.atZone(state.zone).toLocalDate()
    val date = when (next.toLocalDate()) {
        today -> stringResource(R.string.today)
        today.plusDays(1) -> stringResource(R.string.tomorrow)
        else -> next.toLocalDate().toString()
    }
    Text(stringResource(R.string.alarm_time, date, next.format(DateTimeFormatter.ofPattern("HH:mm"))))
    val minutes = ((at - state.now.toEpochMilli()).coerceAtLeast(0) + 59999) / 60000
    Text(stringResource(R.string.remaining, minutes / 60, minutes % 60), style = MaterialTheme.typography.bodyMedium)
}

@AppPreviews
@Composable
private fun PreviewHome() {
    ScreenPreview { state ->
        AlarmList(HomeState(if (state == ScreenState.Loading) null else emptyList(), state == ScreenState.Error),
            emptySet(), Modifier, {}, {}, {}, {})
    }
}

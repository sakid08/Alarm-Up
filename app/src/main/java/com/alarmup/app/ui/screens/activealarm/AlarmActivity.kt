package com.alarmup.app.ui.screens.activealarm

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import android.os.Build
import android.os.Bundle
import android.view.WindowManager.LayoutParams
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.alarmup.app.domain.gateway.AlarmEngine
import com.alarmup.app.domain.time.TimeZoneProvider
import dagger.hilt.android.AndroidEntryPoint
import java.time.Instant
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AlarmActivity : ComponentActivity() {
    @Inject lateinit var engine: AlarmEngine
    @Inject lateinit var zones: TimeZoneProvider

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(LayoutParams.FLAG_SHOW_WHEN_LOCKED or LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            val session by engine.active.collectAsStateWithLifecycle()
            AlarmUpTheme {
                val current = session
                if (current == null) LaunchedEffect(Unit) { finishAndRemoveTask() }
                else ActiveAlarmScreen(current, zones.current(), {
                    lifecycleScope.launch { engine.snooze(current.trigger.key) }
                }) {
                    lifecycleScope.launch { engine.stop(current.trigger.key) }
                }
            }
        }
    }
}

@Composable
fun ActiveAlarmScreen(session: ActiveAlarm, zone: java.time.ZoneId, onSnooze: () -> Unit, onStop: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(Space.normal),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Space.normal, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Instant.ofEpochMilli(session.trigger.at).atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm")),
                style = ClockStyle)
            Text(session.label.ifBlank { stringResource(R.string.active_alarm) },
                style = MaterialTheme.typography.titleLarge, maxLines = 2)
            Text(Instant.ofEpochMilli(session.trigger.at).atZone(zone).format(
                DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.LONG)))
            val unnamed = stringResource(R.string.active_alarm)
            if (session.others.isNotEmpty()) Text(stringResource(R.string.also_due,
                session.others.joinToString { it.ifBlank { unnamed } }))
            if (session.audioError) StatusBanner(stringResource(R.string.audio_error))
            if (session.singleIntensity) Text(stringResource(R.string.single_intensity))
            if (session.snoozeError) StatusBanner(stringResource(R.string.snooze_error))
            }
            if (session.canSnooze) {
                ActiveAlarmButton(stringResource(R.string.snooze_time, session.config.snoozeMinutes), false, onSnooze)
                Spacer(Modifier.height(Space.medium))
            }
            ActiveAlarmButton(stringResource(R.string.stop), true, onStop)
        }
    }
}

@AppPreviews
@Composable
private fun PreviewActive() {
    AlarmUpTheme {
        ActiveAlarmScreen(ActiveAlarm(AlarmTrigger(1, 1, 0), stringResource(R.string.preview_label)),
            java.time.ZoneOffset.UTC, {}) {}
    }
}

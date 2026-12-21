package com.alarmup.app.ui.screens.home

import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.repository.AlarmRepository
import com.alarmup.app.domain.time.*
import java.time.*
import javax.inject.Inject
import javax.inject.Singleton
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class Editor(val original: Alarm?, val draft: AlarmDraft, val initial: AlarmDraft = draft)
data class HomeState(
    val alarms: List<Alarm>? = null,
    val error: Boolean = false,
    val access: Access = Access(false, false, false),
    val now: Instant = Instant.EPOCH,
    val zone: ZoneId = ZoneOffset.UTC,
    val editor: Editor? = null,
    val muted: Boolean = false,
    val busy: Boolean = false,
    val result: ChangeResult? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val engine: AlarmEngine,
    private val repository: AlarmRepository,
    private val permissions: PermissionChecker,
    private val audio: AudioFocus,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
) : ViewModel() {
    private val mutable = MutableStateFlow(HomeState(now = clock.instant(), zone = zones.current()))
    val state = mutable.asStateFlow()
    val playbackWarning = engine.playbackWarning
    fun acknowledgePlaybackWarning() = engine.acknowledgePlaybackWarning()
    val active = engine.active
    val blocked = engine.blocked
    private var observer: Job? = null
    var notificationExplained = false
    private var afterPermission: (() -> Unit)? = null

    init {
        observe()
        viewModelScope.launch {
            while (isActive) {
                mutable.update { it.copy(now = clock.instant(), zone = zones.current()) }
                delay(60_000 - Math.floorMod(clock.millis(), 60_000L))
            }
        }
    }

    private fun observe() {
        observer?.cancel()
        observer = viewModelScope.launch {
            repository.observe().catch { mutable.update { it.copy(error = true) } }.collect { rows ->
                val ordered = rows.sortedBy { if (it.enabled) it.next ?: Long.MAX_VALUE else Long.MAX_VALUE }
                mutable.update { it.copy(alarms = ordered, error = false, now = clock.instant()) }
            }
        }
    }

    fun refresh() {
        val access = Access(permissions.canScheduleExactAlarms(), permissions.canPostNotifications(),
            permissions.canUseFullScreenIntent())
        mutable.update { it.copy(muted = audio.muted(), access = access, zone = zones.current(), now = clock.instant()) }
        if (state.value.error) observe()
        viewModelScope.launch {
            try { engine.reconcile() }
            catch (_: Exception) { mutable.update { it.copy(result = ChangeResult.FAILED) } }
        }
    }

    fun edit(alarm: Alarm?) {
        val draft = alarm?.draft ?: AlarmDraft(clock.instant().atZone(zones.current()).toLocalTime()
            .plusMinutes(2).withSecond(0).withNano(0))
        mutable.update { it.copy(editor = Editor(alarm, draft), result = null) }
    }

    fun draft(value: AlarmDraft) = mutable.update {
        it.copy(editor = it.editor?.copy(draft = value), result = null)
    }
    fun dismiss() = mutable.update { it.copy(editor = null, result = null) }
    fun acknowledge() = mutable.update { it.copy(result = null) }
    fun defer(action: () -> Unit) { afterPermission = action }
    fun resumeAction() {
        refresh()
        val action = afterPermission
        afterPermission = null
        action?.invoke()
    }

    private fun submit(action: suspend () -> ChangeResult) {
        if (state.value.busy) return
        mutable.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = try { action() } catch (_: Exception) { ChangeResult.FAILED }
            mutable.update {
                it.copy(busy = false, result = result.takeUnless { r -> r == ChangeResult.SAVED },
                    editor = it.editor.takeIf { result == ChangeResult.EXPIRED })
            }
        }
    }

    fun save() {
        val editor = state.value.editor ?: return
        submit { engine.save(editor.original, editor.draft.copy(label = editor.draft.label.trim())) }
    }
    fun duplicate(alarm: Alarm) = submit { engine.duplicate(alarm) }
    fun remove(alarm: Alarm) = submit { engine.remove(alarm) }
    fun toggle(alarm: Alarm) = submit { engine.enable(alarm, !alarm.enabled) }
    fun cancel(t: AlarmTrigger) = submit { engine.cancelSnooze(t); ChangeResult.SAVED }
    fun snooze(session: ActiveAlarm) { viewModelScope.launch { engine.snooze(session.trigger.key) } }
    fun stop(session: ActiveAlarm) { viewModelScope.launch { engine.stop(session.trigger.key) } }
}

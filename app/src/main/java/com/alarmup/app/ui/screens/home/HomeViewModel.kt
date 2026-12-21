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
    val savedOff: Boolean = false,
    val muted: Boolean = false,
    val busy: Boolean = false,
    val result: ChangeResult? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val engine: AlarmEngine,
    private val repository: AlarmRepository,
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

    fun refresh(facts: PermissionFacts? = null) {
        mutable.update { it.copy(muted = facts?.muted ?: it.muted, access = facts?.access ?: it.access,
            zone = zones.current(), now = clock.instant()) }
        if (state.value.error) observe()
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
    private fun submit(creating: Boolean = false, action: suspend () -> ChangeResult) {
        if (state.value.busy) return
        mutable.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = try { action() } catch (_: Exception) { ChangeResult.FAILED }
            mutable.update {
                it.copy(busy = false, savedOff = creating && result == ChangeResult.BLOCKED, result = result.takeUnless { r -> r == ChangeResult.SAVED },
                    editor = it.editor.takeIf { result == ChangeResult.EXPIRED })
            }
        }
    }

    fun save() {
        val editor = state.value.editor ?: return
        submit(creating = editor.original == null) { engine.save(editor.original, editor.draft.copy(label = editor.draft.label.trim())) }
    }
    fun duplicate(alarm: Alarm) = submit { engine.duplicate(alarm) }
    fun remove(alarm: Alarm) = submit { engine.remove(alarm) }
    fun toggle(alarm: Alarm) = submit { engine.enable(alarm, !alarm.enabled) }
    fun cancel(t: AlarmTrigger) = submit { engine.cancelSnooze(t); ChangeResult.SAVED }
    fun snooze(session: ActiveAlarm) { viewModelScope.launch { engine.snooze(session.trigger.key) } }
    fun stop(session: ActiveAlarm) { viewModelScope.launch { engine.stop(session.trigger.key) } }
}

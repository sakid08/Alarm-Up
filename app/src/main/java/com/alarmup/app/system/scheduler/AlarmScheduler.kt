package com.alarmup.app.system.scheduler

import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.repository.AlarmRepository
import com.alarmup.app.domain.time.*
import java.time.*
import javax.inject.Inject
import javax.inject.Singleton
import com.alarmup.app.di.MainDispatcher
import com.alarmup.app.domain.repository.PreferencesRepository
import com.alarmup.app.domain.usecase.DeleteAlarm
import com.alarmup.app.system.playback.AlarmPlaybackManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class AlarmScheduler @Inject constructor(
    private val db: AlarmRepository,
    private val preferences: PreferencesRepository,
    private val gateway: AlarmClockGateway,
    private val permissions: PermissionChecker,
    private val calculator: NextOccurrenceCalculator,
    private val zones: TimeZoneProvider,
    private val clock: Clock,
    private val playback: AlarmPlaybackManager,
    private val deleteAlarm: DeleteAlarm,
    @MainDispatcher dispatcher: CoroutineDispatcher,
) : AlarmEngine {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val lock = Mutex()
    private val failures = MutableStateFlow<Set<Long>>(emptySet())
    override val blocked = failures.asStateFlow()
    override val active = playback.active
    private var retry: Job? = null

    private suspend fun <T> serialized(action: suspend () -> T): T = withContext(scope.coroutineContext.minusKey(Job)) {
        lock.withLock { withContext(NonCancellable) { action() } }
    }

    private fun program(alarm: Alarm): Boolean {
        val id = alarm.id
        val scheduled = try {
            when {
                !alarm.enabled || alarm.next == null -> {
                    gateway.cancel(id, TriggerKind.REGULAR)
                    true
                }
                !permissions.canScheduleExactAlarms() -> false
                else -> {
                    gateway.schedule(id, TriggerKind.REGULAR, alarm.revision, Instant.ofEpochMilli(alarm.next))
                    true
                }
            }
        } catch (_: RuntimeException) { false }
        failures.value = if (scheduled) failures.value - id else failures.value + id
        return scheduled
    }

    private fun planned(alarm: Alarm, now: Instant, zone: ZoneId, reset: Boolean): Alarm {
        val anchor = if (reset) null else alarm.anchor
        val skip = if (reset) null else alarm.skipped?.takeIf { it > now.toEpochMilli() }
        val next = if (alarm.enabled) calculator.next(alarm.draft, now, anchor, skip, zone) else null
        val day = if (alarm.draft.days == 0 && alarm.draft.date == null)
            anchor ?: next?.atZone(zone)?.toLocalDate() else null
        return alarm.copy(enabled = next != null, next = next?.toEpochMilli(), anchor = day,
            skipped = skip, revision = alarm.revision + if (reset) 1 else 0)
    }

    override suspend fun save(original: Alarm?, draft: AlarmDraft) = serialized {
        change(original, draft, original?.enabled ?: true, false)
    }

    override suspend fun enable(original: Alarm, enabled: Boolean) = serialized {
        change(original, original.draft, enabled, true)
    }

    private suspend fun change(original: Alarm?, draft: AlarmDraft, enabled: Boolean, toggle: Boolean): ChangeResult {
        val zone = zones.current()
        val now = clock.instant()
        val reset = original == null || toggle || !original.draft.sameSchedule(draft)
        if (reset && (enabled || !toggle) && calculator.next(draft, now, zone = zone) == null)
            return ChangeResult.EXPIRED
        val denied = enabled && !permissions.canScheduleExactAlarms()
        val defaults = if (original == null) preferences.preferences.first() else null
        val changed = db.transaction {
            val old = if (original == null) get(insert(draft, requireNotNull(defaults)))!!
                else get(original.id)?.takeIf { it == original } ?: return@transaction null
            val updated = old.copy(draft = draft, enabled = enabled && !(denied && original == null))
            val value = if (reset) planned(updated, now, zone, true) else updated
            persist(value, if (reset) zone.id else pending(old.id)?.second ?: zone.id, reset)
            value
        } ?: return ChangeResult.STALE
        if (reset) {
            gateway.cancel(changed.id, TriggerKind.SNOOZE)
            if (!program(changed)) {
                if (original == null && !permissions.canScheduleExactAlarms()) {
                    val disabled = planned(changed.copy(enabled = false), now, zone, true)
                    db.transaction { persist(disabled, zone.id, true) }
                    program(disabled)
                    return ChangeResult.BLOCKED
                }
                return if (denied) ChangeResult.BLOCKED else ChangeResult.FAILED
            }
        }
        return if (denied) ChangeResult.BLOCKED else ChangeResult.SAVED
    }

    override suspend fun duplicate(original: Alarm) = serialized {
        val defaults = preferences.preferences.first()
        db.transaction {
            if (get(original.id) != original) ChangeResult.STALE else {
                insert(original.draft, defaults, original.id)
                ChangeResult.SAVED
            }
        }
    }

    override suspend fun remove(original: Alarm) = serialized {
        if (db.get(original.id) != original) return@serialized ChangeResult.STALE
        active.value?.takeIf { it.trigger.id == original.id }?.let { close(it, HistoryEventType.STOPPED) }
        deleteAlarm(original.id)
        failures.value = failures.value - original.id
        ChangeResult.SAVED
    }

    private suspend fun close(session: ActiveAlarm, type: HistoryEventType, reason: HistoryReason? = null) {
        playback.release()
        db.transaction { record(session, type, reason) }
    }

    override suspend fun stop(key: String) = end(key, null)

    suspend fun end(key: String, reason: HistoryReason?) = serialized {
        val session = active.value?.takeIf { it.trigger.key == key } ?: return@serialized
        close(session, if (reason == null) HistoryEventType.STOPPED else HistoryEventType.MISSED, reason)
    }

    suspend fun deliver(trigger: AlarmTrigger, serviceFailed: Boolean = false) = serialized {
        val now = clock.instant()
        if (trigger.at > now.toEpochMilli()) return@serialized
        val zone = zones.current()
        val previous = active.value
        val updates = mutableListOf<Alarm>()
        val winner = db.transaction {
            val group = due(trigger.at).mapNotNull { key ->
                val alarm = get(key.id) ?: return@mapNotNull null
                if (!alarm.enabled || alarm.revision != key.revision || alarm.skipped == key.at) null
                else alarm to ActiveAlarm(key, alarm.draft.label)
            }
            if (group.none { it.second.trigger == trigger }) return@transaction null
            val chosen = playback.winner(group.map { it.second })
            for ((alarm, session) in group) {
                check(claim(session.trigger))
                val next = if (alarm.draft.days == 0) alarm.copy(enabled = false, next = null)
                    else planned(alarm, now, zone, false)
                persist(next, zone.id, false)
                updates.add(next)
                when {
                    session != chosen -> record(session, HistoryEventType.INTERRUPTED, HistoryReason.COINCIDENCE)
                    serviceFailed -> record(session, HistoryEventType.MISSED, HistoryReason.SERVICE_START_FAILED)
                    previous != null && previous.trigger.at >= trigger.at ->
                        record(session, HistoryEventType.INTERRUPTED, HistoryReason.REPLACED_BY_NEWER)
                    else -> record(session, HistoryEventType.TRIGGERED)
                }
            }
            chosen
        } ?: return@serialized
        updates.forEach { program(it) }
        if (serviceFailed || previous != null && previous.trigger.at >= trigger.at) return@serialized
        if (previous != null) close(previous, HistoryEventType.INTERRUPTED, HistoryReason.REPLACED_BY_NEWER)
        playback.start(winner, scope) { key, reason -> scope.launch { end(key, reason) } }
    }

    override suspend fun reconcile(mode: Recovery): Unit = serialized {
        val zone = zones.current()
        val now = clock.instant()
        val time = now.toEpochMilli()
        var reevaluate = Long.MAX_VALUE
        val updates = db.transaction {
            orphans().filter { it.trigger != active.value?.trigger }.forEach {
                record(it, HistoryEventType.MISSED)
            }
            all().filter { it.enabled }.mapNotNull { alarm ->
                val outstanding = pending(alarm.id)
                val at = outstanding?.first?.at
                if (at != null && at <= time && mode != Recovery.CLOCK) {
                    val remaining = graceRemaining(at, time, mode == Recovery.NORMAL)
                    if (remaining > 0) {
                        reevaluate = minOf(reevaluate, remaining)
                        return@mapNotNull null
                    }
                    val priorZone = ZoneId.of(outstanding.second)
                    var missed: Instant? = Instant.ofEpochMilli(at)
                    while (missed != null && missed <= now) {
                        val key = AlarmTrigger(alarm.id, alarm.revision, missed.toEpochMilli())
                        if (alarm.skipped != key.at) {
                            record(ActiveAlarm(key, alarm.draft.label), HistoryEventType.MISSED,
                                if (mode == Recovery.BOOT) HistoryReason.DEVICE_OFF else null)
                        }
                        missed = if (alarm.draft.days == 0) null else
                            calculator.next(alarm.draft, missed, null, alarm.skipped, priorZone)
                    }
                }
                var updated = planned(alarm, now, zone, false)
                if (alarm.draft.days == 0 && at != null && at <= time && mode != Recovery.CLOCK)
                    updated = updated.copy(enabled = false, next = null)
                if (mode == Recovery.CLOCK || at != updated.next)
                    updated = updated.copy(revision = alarm.revision + 1)
                if (updated != alarm || outstanding?.second != zone.id) persist(updated, zone.id, false)
                updated
            }
        }
        updates.forEach { program(it) }
        retry?.cancel()
        if (reevaluate != Long.MAX_VALUE) retry = scope.launch {
            delay((time + reevaluate - clock.millis()).coerceAtLeast(0))
            reconcile(Recovery.NORMAL)
        }
    }
}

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
    private val warning = MutableStateFlow(false)
    override val playbackWarning = warning.asStateFlow()
    override fun acknowledgePlaybackWarning() { warning.value = false }

    private fun release() {
        if (active.value?.audioError == true) warning.value = true
        playback.release()
    }
    override val active = playback.active
    private var reconciledExact: Boolean? = null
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
            active.value?.takeIf { it.trigger.id == changed.id }?.let { close(it, HistoryEventType.STOPPED) }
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
        try {
            db.transaction {
                record(session, type, reason)
                get(session.trigger.id)?.takeIf { it.snoozesUsed > 0 || it.snoozeUntil != null }?.let {
                    clear(it)
                }
            }
        } finally {
            release()
        }
        runCatching { gateway.cancel(session.trigger.id, TriggerKind.SNOOZE) }
    }

    private suspend fun AlarmRepository.clear(alarm: Alarm) {
        writeSnooze(alarm.copy(snoozeUntil = null, snoozesUsed = 0,
            snoozeRevision = alarm.snoozeRevision + 1), zones.current().id)
    }

    override suspend fun cancelSnooze(trigger: AlarmTrigger) = serialized {
        val alarm = db.get(trigger.id)?.takeIf { it.snooze() == trigger } ?: return@serialized
        db.transaction { clear(alarm) }
        gateway.cancel(trigger.id, TriggerKind.SNOOZE)
        if (!alarm.enabled) failures.value -= alarm.id
    }

    private fun scheduleSnooze(t: AlarmTrigger) {
        check(permissions.canScheduleExactAlarms())
        gateway.schedule(t.id, t.kind, t.revision, Instant.ofEpochMilli(t.at))
    }

    private suspend fun AlarmRepository.confirm(alarm: Alarm, t: AlarmTrigger, session: ActiveAlarm) {
        writeSnooze(alarm.copy(snoozeUntil = t.at, snoozeRevision = t.revision,
            snoozesUsed = session.used + 1), zones.current().id)
        record(session, HistoryEventType.SNOOZED)
    }

    override suspend fun snooze(key: String) = serialized {
        val session = active.value?.takeIf { it.trigger.key == key && it.canSnooze } ?: return@serialized
        if (playback.expired()) {
            close(session, HistoryEventType.MISSED, HistoryReason.AUTO_EXPIRED)
            return@serialized
        }
        val alarm = try { db.get(session.trigger.id) } catch (_: Exception) { null }
            ?: return@serialized playback.snoozeFailed()
        val t = AlarmTrigger(alarm.id, alarm.snoozeRevision + 1,
            clock.millis() + session.config.snoozeMinutes * 60_000L, TriggerKind.SNOOZE)
        try {
            db.transaction { reserve(t, zones.current().id) }
            scheduleSnooze(t)
            db.transaction { confirm(alarm, t, session) }
        } catch (_: Exception) {
            playback.snoozeFailed()
            runCatching { gateway.cancel(t.id, t.kind) }
            runCatching {
                db.transaction { writeSnooze(alarm.copy(snoozeRevision = t.revision), zones.current().id) }
                alarm.snooze()?.copy(revision = t.revision)?.let(::scheduleSnooze)
            }
            return@serialized
        }
        release()
    }

    // A cold delivery can arrive before the first ordinary reconciliation.
    private suspend fun recoverReservations(now: Long, deliveredAt: Long? = null): List<AlarmTrigger> {
        val reservations = db.reservations()
        for (t in reservations) {
            if (deliveredAt != null && deliveredAt != t.at) continue
            val alarm = db.get(t.id) ?: continue
            val source = db.orphans().firstOrNull { it.trigger.id == t.id }
            if (source?.trigger == active.value?.trigger && source != null) continue
            if (source == null || t.revision != alarm.snoozeRevision + 1 ||
                alarm.snoozesUsed >= alarm.config.maxSnoozes) {
                db.transaction { writeSnooze(alarm, zones.current().id) }
                continue
            }
            if (t.at > now && runCatching { scheduleSnooze(t) }.isFailure) {
                failures.value += t.id
                continue
            }
            db.transaction { confirm(alarm, t, source.copy(used = alarm.snoozesUsed)) }
        }
        return reservations
    }

    override suspend fun stop(key: String) = end(key, null)

    suspend fun end(key: String, reason: HistoryReason?) = serialized {
        val session = active.value?.takeIf { it.trigger.key == key } ?: return@serialized
        close(session, if (reason == null) HistoryEventType.STOPPED else HistoryEventType.MISSED, reason)
    }

    fun received(t: AlarmTrigger) = playback.mark("received ${t.key} lateMs=${clock.millis() - t.at}")
    fun serviceStarted() = playback.mark("service")
    suspend fun deliver(trigger: AlarmTrigger, serviceFailed: Boolean = false) = serialized {
        val now = clock.instant()
        if (trigger.at > now.toEpochMilli()) return@serialized
        val zone = zones.current()
        playback.mark("roomStart")
        recoverReservations(now.toEpochMilli(), trigger.at)
        val previous = active.value
        val updates = mutableListOf<Alarm>()
        val winner = db.transaction {
            val group = due(trigger.at).mapNotNull { key ->
                val alarm = get(key.id) ?: return@mapNotNull null
                val regular = key.kind == TriggerKind.REGULAR
                val valid = if (regular) alarm.enabled && alarm.trigger() == key && alarm.skipped != key.at
                    else alarm.snooze() == key
                if (!valid) null else alarm to ActiveAlarm(key, alarm.draft.label, alarm.config,
                    if (regular) 0 else alarm.snoozesUsed)
            }
            if (group.none { it.second.trigger == trigger }) return@transaction null
            val chosen = playback.winner(group.map { it.second })
            for ((alarm, session) in group) {
                check(claim(session.trigger))
                if (session.trigger.kind == TriggerKind.REGULAR) {
                    val next = if (alarm.draft.days == 0) alarm.copy(enabled = false, next = null)
                        else planned(alarm, now, zone, false)
                    persist(next, zone.id, false)
                    updates.add(next)
                } else {
                    val keep = session == chosen && !serviceFailed && (previous == null || previous.trigger.at < trigger.at)
                    writeSnooze(alarm.copy(snoozeUntil = null, snoozesUsed = if (keep) alarm.snoozesUsed else 0), zone.id)
                }
                when {
                    session != chosen -> record(session, HistoryEventType.INTERRUPTED, HistoryReason.COINCIDENCE)
                    serviceFailed -> record(session, HistoryEventType.MISSED, HistoryReason.SERVICE_START_FAILED)
                    previous != null && previous.trigger.at >= trigger.at ->
                        record(session, HistoryEventType.INTERRUPTED, HistoryReason.REPLACED_BY_NEWER)
                    else -> record(session, HistoryEventType.TRIGGERED)
                }
            }
            chosen.copy(others = group.map { it.second }.filter { it != chosen }.map { it.label },
                config = chosen.config.copy(fileName = chosen.config.soundId?.let { sound(it) }))
        } ?: return@serialized
        playback.mark("roomEnd")
        updates.forEach { program(it) }
        playback.mark("scheduled")
        if (serviceFailed || previous != null && previous.trigger.at >= trigger.at) return@serialized
        if (previous != null) close(previous, HistoryEventType.INTERRUPTED, HistoryReason.REPLACED_BY_NEWER)
        val intensity = runCatching { preferences.preferences.first().vibrationIntensity }
            .getOrDefault(VibrationIntensity.NORMAL)
        playback.start(winner.copy(config = winner.config.copy(intensity = intensity)), scope) { key, reason -> scope.launch { end(key, reason) } }
    }

    override suspend fun reconcile(mode: Recovery): Unit = serialized {
        val zone = zones.current()
        val now = clock.instant()
        val exact = permissions.canScheduleExactAlarms()
        if (mode == Recovery.ACCESS && reconciledExact == exact && failures.value.isEmpty()) return@serialized
        val ordinary = mode == Recovery.NORMAL || mode == Recovery.ACCESS
        val time = now.toEpochMilli()
        var reevaluate = Long.MAX_VALUE
        val restored = recoverReservations(time).toSet()
        val snoozes = mutableListOf<AlarmTrigger>()
        val updates = db.transaction {
            val reservedIds = reservations().map { it.id }.toSet()
            orphans().filter { it.trigger != active.value?.trigger && it.trigger.id !in reservedIds }.forEach {
                record(it, HistoryEventType.MISSED)
                get(it.trigger.id)?.takeIf { row -> row.snoozeUntil == null && row.snoozesUsed > 0 }?.let { row -> clear(row) }
            }
            for (alarm in all()) {
                val t = alarm.snooze() ?: continue
                val remaining = graceRemaining(t.at, time, ordinary)
                when {
                    t.at > time -> if (t !in restored) snoozes.add(t)
                    remaining > 0 -> reevaluate = minOf(reevaluate, remaining)
                    else -> {
                        record(ActiveAlarm(t, alarm.draft.label), HistoryEventType.MISSED,
                            if (mode == Recovery.BOOT) HistoryReason.DEVICE_OFF else null)
                        clear(alarm)
                    }
                }
            }
            all().filter { it.enabled }.mapNotNull { alarm ->
                val outstanding = pending(alarm.id)
                val at = outstanding?.first?.at
                if (at != null && at <= time && mode != Recovery.CLOCK) {
                    val remaining = graceRemaining(at, time, ordinary)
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
        val pendingIds = snoozes.map { it.id } + updates.map { it.id } + db.reservations().map { it.id }
        failures.value = failures.value.intersect(pendingIds.toSet())
        snoozes.forEach {
            failures.value = if (runCatching { scheduleSnooze(it) }.isFailure) failures.value + it.id
                else if (updates.none { row -> row.id == it.id }) failures.value - it.id else failures.value
        }
        reconciledExact = exact
        retry?.cancel()
        if (reevaluate != Long.MAX_VALUE) retry = scope.launch {
            delay((time + reevaluate - clock.millis()).coerceAtLeast(0))
            reconcile(Recovery.NORMAL)
        }
    }
}

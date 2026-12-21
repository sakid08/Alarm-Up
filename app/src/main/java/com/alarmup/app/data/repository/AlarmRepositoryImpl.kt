package com.alarmup.app.data.repository

import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.repository.AlarmRepository
import com.alarmup.app.domain.time.*
import java.time.*
import javax.inject.Inject
import javax.inject.Singleton
import androidx.room.withTransaction
import com.alarmup.app.data.local.db.AlarmUpDatabase
import com.alarmup.app.data.local.db.entity.*
import java.util.UUID
import kotlinx.coroutines.flow.map

private fun AlarmEntity.model() = Alarm(
    id, AlarmDraft(LocalTime.of(hour, minute), label, daysMask, oneTimeDate?.let(LocalDate::ofEpochDay)),
    enabled, regularRevision, onceAnchorDay?.let(LocalDate::ofEpochDay), skippedTriggerAt, nextTriggerAt,
    snoozeRevision, snoozeUntil, snoozesUsed,
    PlaybackConfig(loop, maxPlaySeconds, initialVolume, maxVolume, rampEnabled, rampDurationSec,
        vibrationEnabled, snoozeMinutes, maxSnoozes, singleSoundId),
)

private fun AlarmOccurrenceEntity.trigger() = AlarmTrigger(alarmId, revision, scheduledFor, kind)
private fun AlarmTrigger.row(zone: String) = AlarmOccurrenceEntity(
    id, kind, revision, at, OccurrenceState.PENDING, zone,
)

class AlarmRepositoryImpl @Inject constructor(private val db: AlarmUpDatabase, private val clock: Clock) : AlarmRepository {
    private val alarms = db.alarmDao()
    private val occurrences = db.alarmOccurrenceDao()
    override fun observe() = alarms.observeAll().map { list -> list.map { it.model() } }
    override suspend fun <T> transaction(block: suspend AlarmRepository.() -> T): T =
        db.withTransaction { block(this@AlarmRepositoryImpl) }
    override suspend fun all() = alarms.all().map { it.model() }
    override suspend fun get(id: Long) = alarms.find(id)?.model()

    override suspend fun insert(draft: AlarmDraft, defaults: AppPreferences, source: Long?): Long {
        val now = clock.millis()
        val uuid = UUID.randomUUID().toString()
        val entity = if (source != null) {
            requireNotNull(alarms.find(source)).copy(
                id = 0, uuid = uuid, enabled = false, regularRevision = 0, snoozeRevision = 0,
                onceAnchorDay = null, skippedTriggerAt = null, snoozeUntil = null, snoozesUsed = 0,
                nextTriggerAt = null, lastPlayedSoundId = null, createdAt = now, updatedAt = now,
            )
        } else AlarmEntity(
            uuid = uuid, label = draft.label, hour = draft.time.hour, minute = draft.time.minute,
            repeatType = if (draft.days == 0) RepeatType.ONCE else RepeatType.WEEKLY,
            daysMask = draft.days, oneTimeDate = draft.date?.toEpochDay(), enabled = false,
            soundMode = SoundMode.SINGLE, loop = true, maxPlaySeconds = 300,
            initialVolume = defaults.initialVolume, maxVolume = 100, rampEnabled = false,
            rampDurationSec = defaults.rampDurationSec, vibrationEnabled = defaults.vibrationEnabled,
            snoozeMinutes = defaults.snoozeMinutes, maxSnoozes = defaults.maxSnoozes,
            createdAt = now, updatedAt = now,
        )
        val id = alarms.insert(entity)
        if (source != null) db.alarmSoundDao().apply {
            soundIds(source).forEach { insert(AlarmSoundCrossRef(id, it)) }
        }
        return id
    }

    override suspend fun persist(alarm: Alarm, zone: String, reset: Boolean) {
        val old = requireNotNull(alarms.find(alarm.id))
        val d = alarm.draft
        val updated = old.copy(
            label = d.label, hour = d.time.hour, minute = d.time.minute, daysMask = d.days,
            repeatType = if (d.days == 0) RepeatType.ONCE else RepeatType.WEEKLY,
            oneTimeDate = d.date?.toEpochDay(), enabled = alarm.enabled, regularRevision = alarm.revision,
            onceAnchorDay = alarm.anchor?.toEpochDay(), skippedTriggerAt = alarm.skipped,
            nextTriggerAt = alarm.next, updatedAt = clock.millis(),
        )
        alarms.update(if (reset) updated.copy(snoozeRevision = old.snoozeRevision + 1,
            snoozeUntil = null, snoozesUsed = 0) else updated)
        if (reset) occurrences.discard(alarm.id)
        if (reset) occurrences.cancelPending(alarm.id, TriggerKind.SNOOZE)
        val next = alarm.trigger()?.row(zone)
        if (next == null) occurrences.cancelPending(alarm.id, TriggerKind.REGULAR)
        else if (occurrences.pending(alarm.id) != next) occurrences.replacePending(next)
    }

    override suspend fun sound(id: Long) = db.soundDao().find(id)?.fileName
    override suspend fun reservations() = occurrences.reservations().map { it.trigger() }
    override suspend fun reserve(trigger: AlarmTrigger, zone: String) {
        occurrences.insert(trigger.row(zone).copy(state = OccurrenceState.RESERVED))
    }

    override suspend fun writeSnooze(alarm: Alarm, zone: String) {
        val old = requireNotNull(alarms.find(alarm.id))
        alarms.update(old.copy(snoozeRevision = alarm.snoozeRevision, snoozeUntil = alarm.snoozeUntil,
            snoozesUsed = alarm.snoozesUsed, updatedAt = clock.millis()))
        occurrences.discard(alarm.id)
        occurrences.cancelPending(alarm.id, TriggerKind.SNOOZE)
        alarm.snooze()?.let { occurrences.insert(it.row(zone)) }
    }

    override suspend fun delete(id: Long) { alarms.delete(id) }
    override suspend fun due(at: Long) = occurrences.pendingAt(at)
        .map { it.trigger() }
    override suspend fun pending(id: Long) = occurrences.pending(id)?.let { it.trigger() to it.zoneId }
    override suspend fun claim(trigger: AlarmTrigger) = occurrences.claim(trigger.row("UTC"))
    override suspend fun orphans() = occurrences.claimed().mapNotNull { row ->
        alarms.find(row.alarmId)?.let { ActiveAlarm(row.trigger(), it.label) }
    }

    override suspend fun record(active: ActiveAlarm, type: HistoryEventType, reason: HistoryReason?) {
        val t = active.trigger
        if (active.audioError) db.alarmHistoryDao().audioError(t.id, t.kind, t.revision, t.at)
        db.alarmHistoryDao().insert(AlarmHistoryEntity(
            alarmId = alarms.find(t.id)?.id, alarmLabelSnapshot = active.label, eventType = type,
            reason = reason, scheduledFor = t.at, occurredAt = clock.millis(),
            kind = t.kind, revision = t.revision,
        ))
        if (type != HistoryEventType.TRIGGERED && occurrences.finish(t.row("UTC"))) {
            occurrences.prune(t.id, t.kind, t.revision, t.at)
        }
    }
}

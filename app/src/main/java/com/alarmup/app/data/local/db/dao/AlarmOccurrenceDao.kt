package com.alarmup.app.data.local.db.dao

import androidx.room.*
import com.alarmup.app.data.local.db.entity.AlarmOccurrenceEntity
import com.alarmup.app.domain.model.OccurrenceState
import com.alarmup.app.domain.model.TriggerKind

@Dao
abstract class AlarmOccurrenceDao {
    @Query("SELECT * FROM alarm_occurrences WHERE state = 'CLAIMED'")
    abstract suspend fun claimed(): List<AlarmOccurrenceEntity>

    @Query("SELECT * FROM alarm_occurrences WHERE state = 'PENDING' AND kind = 'REGULAR' AND alarmId = :id")
    abstract suspend fun pending(id: Long): AlarmOccurrenceEntity?

    @Query("DELETE FROM alarm_occurrences WHERE alarmId = :id AND kind = :kind AND state = 'FINISHED' AND (revision != :revision OR scheduledFor < :at)")
    abstract suspend fun prune(id: Long, kind: TriggerKind, revision: Long, at: Long)
    @Query("DELETE FROM alarm_occurrences WHERE alarmId = :id AND kind = :kind AND state = 'PENDING'")
    abstract suspend fun cancelPending(id: Long, kind: TriggerKind)

    @Query("SELECT * FROM alarm_occurrences WHERE state = 'RESERVED'")
    abstract suspend fun reservations(): List<AlarmOccurrenceEntity>

    @Query("DELETE FROM alarm_occurrences WHERE alarmId = :id AND state = 'RESERVED'")
    abstract suspend fun discard(id: Long)

    @Insert abstract suspend fun insert(value: AlarmOccurrenceEntity)

    @Transaction
    open suspend fun replacePending(value: AlarmOccurrenceEntity) {
        require(value.state == OccurrenceState.PENDING)
        cancelPending(value.alarmId, value.kind)
        insert(value)
    }

    @Query("SELECT * FROM alarm_occurrences WHERE alarmId = :id ORDER BY scheduledFor")
    abstract suspend fun byAlarm(id: Long): List<AlarmOccurrenceEntity>

    @Query("SELECT * FROM alarm_occurrences WHERE state = 'PENDING' AND scheduledFor = :at ORDER BY alarmId")
    abstract suspend fun pendingAt(at: Long): List<AlarmOccurrenceEntity>

    @Query("""
        UPDATE alarm_occurrences SET state = :target WHERE alarmId = :id AND kind = :kind
        AND revision = :revision AND scheduledFor = :at AND state = :expected
    """)
    protected abstract suspend fun transition(
        id: Long, kind: TriggerKind, revision: Long, at: Long,
        expected: OccurrenceState, target: OccurrenceState,
    ): Int

    suspend fun claim(value: AlarmOccurrenceEntity): Boolean = with(value) {
        transition(alarmId, kind, revision, scheduledFor, OccurrenceState.PENDING, OccurrenceState.CLAIMED) == 1
    }

    suspend fun finish(value: AlarmOccurrenceEntity): Boolean = with(value) {
        transition(alarmId, kind, revision, scheduledFor, OccurrenceState.CLAIMED, OccurrenceState.FINISHED) == 1
    }
}

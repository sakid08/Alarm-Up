package com.alarmup.app.data.local.db.dao

import androidx.room.*
import com.alarmup.app.data.local.db.entity.AlarmHistoryEntity

@Dao
abstract class AlarmHistoryDao {
    @Query("""UPDATE alarm_history SET reason = 'PLAYBACK_ERROR' WHERE alarmId = :id
        AND kind = :kind AND revision = :revision AND scheduledFor = :at AND eventType = 'TRIGGERED'""")
    abstract suspend fun audioError(id: Long, kind: com.alarmup.app.domain.model.TriggerKind, revision: Long, at: Long)

    @Insert protected abstract suspend fun append(event: AlarmHistoryEntity): Long

    @Query("DELETE FROM alarm_history WHERE id NOT IN (SELECT id FROM alarm_history ORDER BY occurredAt DESC, id DESC LIMIT 500)")
    protected abstract suspend fun prune()

    @Transaction
    open suspend fun insert(event: AlarmHistoryEntity): Long {
        val id = append(event)
        prune()
        return id
    }

    @Query("SELECT * FROM alarm_history ORDER BY occurredAt DESC, id DESC")
    abstract suspend fun latest(): List<AlarmHistoryEntity>
}

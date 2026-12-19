package com.alarmup.app.data.local.db.entity

import androidx.room.*
import com.alarmup.app.domain.model.*

@Entity(
    tableName = "alarm_history",
    indices = [Index("alarmId"), Index("occurredAt")],
    foreignKeys = [ForeignKey(AlarmEntity::class, ["id"], ["alarmId"], onDelete = ForeignKey.SET_NULL)],
)
data class AlarmHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alarmId: Long?,
    val alarmLabelSnapshot: String,
    val eventType: HistoryEventType,
    val reason: HistoryReason? = null,
    val scheduledFor: Long?,
    val occurredAt: Long,
    val kind: TriggerKind,
    val revision: Long,
)

package com.alarmup.app.data.local.db.entity

import androidx.room.*
import com.alarmup.app.domain.model.*

@Entity(
    tableName = "alarm_occurrences",
    primaryKeys = ["alarmId", "kind", "revision", "scheduledFor"],
    indices = [Index(value = ["state", "scheduledFor"])],
    foreignKeys = [ForeignKey(AlarmEntity::class, ["id"], ["alarmId"], onDelete = ForeignKey.CASCADE)],
)
data class AlarmOccurrenceEntity(
    val alarmId: Long,
    val kind: TriggerKind,
    val revision: Long,
    val scheduledFor: Long,
    val state: OccurrenceState,
    val zoneId: String,
)

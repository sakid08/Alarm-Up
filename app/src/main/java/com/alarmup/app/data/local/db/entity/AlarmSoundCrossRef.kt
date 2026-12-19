package com.alarmup.app.data.local.db.entity

import androidx.room.*

@Entity(
    tableName = "alarm_sounds",
    primaryKeys = ["alarmId", "soundId"],
    indices = [Index("soundId")],
    foreignKeys = [
        ForeignKey(AlarmEntity::class, ["id"], ["alarmId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(SoundEntity::class, ["id"], ["soundId"], onDelete = ForeignKey.CASCADE),
    ],
)
data class AlarmSoundCrossRef(val alarmId: Long, val soundId: Long)

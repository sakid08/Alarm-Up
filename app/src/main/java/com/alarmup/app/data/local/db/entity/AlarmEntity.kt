package com.alarmup.app.data.local.db.entity

import androidx.room.*
import com.alarmup.app.domain.model.*

@Entity(
    tableName = "alarms",
    indices = [
        Index("uuid", unique = true), Index("singleSoundId"), Index("lastPlayedSoundId"),
        Index("vibrationPatternId"),
    ],
    foreignKeys = [
        ForeignKey(SoundEntity::class, ["id"], ["singleSoundId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(SoundEntity::class, ["id"], ["lastPlayedSoundId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(VibrationPatternEntity::class, ["id"], ["vibrationPatternId"], onDelete = ForeignKey.SET_NULL),
    ],
)
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val label: String,
    val hour: Int,
    val minute: Int,
    val repeatType: RepeatType,
    val daysMask: Int = 0,
    val oneTimeDate: Long? = null,
    val enabled: Boolean,
    val skippedTriggerAt: Long? = null,
    val snoozeUntil: Long? = null,
    val snoozesUsed: Int = 0,
    val regularRevision: Long = 0,
    val snoozeRevision: Long = 0,
    val onceAnchorDay: Long? = null,
    val nextTriggerAt: Long? = null,
    val soundMode: SoundMode,
    val singleSoundId: Long? = null,
    val lastPlayedSoundId: Long? = null,
    val loop: Boolean,
    val maxPlaySeconds: Int,
    val initialVolume: Int,
    val maxVolume: Int,
    val rampEnabled: Boolean,
    val rampDurationSec: Int,
    val vibrationEnabled: Boolean,
    val vibrationPatternId: Long? = null,
    val snoozeMinutes: Int,
    val maxSnoozes: Int,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(hour in 0..23 && minute in 0..59)
        when (repeatType) {
            RepeatType.ONCE -> require(daysMask == 0 && (oneTimeDate == null || onceAnchorDay == null))
            RepeatType.WEEKLY -> require(daysMask in 1..127 && oneTimeDate == null && onceAnchorDay == null)
        }
        require(maxVolume in 0..100 && initialVolume in 0..maxVolume)
        require(snoozeMinutes > 0 && snoozesUsed in 0..maxSnoozes)
        require(maxPlaySeconds > 0 && rampDurationSec > 0)
    }
}

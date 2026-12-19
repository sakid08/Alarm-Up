package com.alarmup.app.data.local.db.entity

import androidx.room.*

@Entity(tableName = "vibration_patterns", indices = [Index("uuid", unique = true)])
data class VibrationPatternEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val name: String,
    val segmentsJson: String,
    val repeatCount: Int,
    val isBuiltIn: Boolean,
    val createdAt: Long,
)

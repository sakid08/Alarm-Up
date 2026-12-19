package com.alarmup.app.data.local.db.entity

import androidx.room.*

@Entity(tableName = "sounds", indices = [Index("uuid", unique = true), Index("displayName")])
data class SoundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val displayName: String,
    val fileName: String,
    val format: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val isFavorite: Boolean,
    val createdAt: Long,
)

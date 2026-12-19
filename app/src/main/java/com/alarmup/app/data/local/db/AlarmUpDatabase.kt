package com.alarmup.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.alarmup.app.data.local.db.converter.DatabaseConverters
import com.alarmup.app.data.local.db.dao.*
import com.alarmup.app.data.local.db.entity.*

@Database(
    entities = [
        AlarmEntity::class,
        SoundEntity::class,
        VibrationPatternEntity::class,
        AlarmSoundCrossRef::class,
        AlarmHistoryEntity::class,
        AlarmOccurrenceEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(DatabaseConverters::class)
abstract class AlarmUpDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun soundDao(): SoundDao
    abstract fun vibrationPatternDao(): VibrationPatternDao
    abstract fun alarmSoundDao(): AlarmSoundDao
    abstract fun alarmHistoryDao(): AlarmHistoryDao
    abstract fun alarmOccurrenceDao(): AlarmOccurrenceDao
}

package com.alarmup.app.data.local.db.dao

import androidx.room.*
import com.alarmup.app.data.local.db.entity.AlarmSoundCrossRef

@Dao
interface AlarmSoundDao {
    @Insert suspend fun insert(link: AlarmSoundCrossRef)
    @Delete suspend fun delete(link: AlarmSoundCrossRef)
    @Query("SELECT soundId FROM alarm_sounds WHERE alarmId = :alarmId ORDER BY soundId")
    suspend fun soundIds(alarmId: Long): List<Long>
}

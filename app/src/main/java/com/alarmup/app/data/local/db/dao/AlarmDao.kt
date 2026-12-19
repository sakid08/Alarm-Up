package com.alarmup.app.data.local.db.dao

import androidx.room.*
import com.alarmup.app.data.local.db.entity.AlarmEntity

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY id")
    suspend fun all(): List<AlarmEntity>
    @Insert suspend fun insert(value: AlarmEntity): Long
    @Update suspend fun update(value: AlarmEntity): Int
    @Query("SELECT * FROM alarms WHERE id = :id")
    suspend fun find(id: Long): AlarmEntity?
    @Query("SELECT * FROM alarms ORDER BY id")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<AlarmEntity>>
    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun delete(id: Long): Int
}

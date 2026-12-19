package com.alarmup.app.data.local.db.dao

import androidx.room.*
import com.alarmup.app.data.local.db.entity.VibrationPatternEntity

@Dao
interface VibrationPatternDao {
    @Insert suspend fun insert(value: VibrationPatternEntity): Long
    @Update suspend fun update(value: VibrationPatternEntity): Int
    @Query("SELECT * FROM vibration_patterns WHERE id = :id")
    suspend fun find(id: Long): VibrationPatternEntity?
    @Query("SELECT * FROM vibration_patterns ORDER BY id")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<VibrationPatternEntity>>
    @Query("DELETE FROM vibration_patterns WHERE id = :id")
    suspend fun delete(id: Long): Int
}

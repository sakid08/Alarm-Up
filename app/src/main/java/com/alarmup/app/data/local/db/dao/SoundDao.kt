package com.alarmup.app.data.local.db.dao

import androidx.room.*
import com.alarmup.app.data.local.db.entity.SoundEntity

@Dao
interface SoundDao {
    @Insert suspend fun insert(value: SoundEntity): Long
    @Update suspend fun update(value: SoundEntity): Int
    @Query("SELECT * FROM sounds WHERE id = :id")
    suspend fun find(id: Long): SoundEntity?
    @Query("SELECT * FROM sounds ORDER BY id")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<SoundEntity>>
    @Query("DELETE FROM sounds WHERE id = :id")
    suspend fun delete(id: Long): Int
}

package com.alarmup.app.data.local.db.dao

import androidx.room.*
import com.alarmup.app.data.local.db.entity.SoundEntity

@Dao
interface SoundDao {
    // Each tap changes the stored value, even before the previous Room emission reaches the UI.
    @Query("UPDATE sounds SET isFavorite = NOT isFavorite WHERE id = :id")
    suspend fun toggleFavorite(id: Long): Int
    @Query("SELECT EXISTS(SELECT 1 FROM sounds WHERE uuid = :uuid)")
    suspend fun containsUuid(uuid: String): Boolean
    @Query("SELECT fileName FROM sounds")
    suspend fun files(): List<String>
    @Query("UPDATE sounds SET displayName = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String): Int
    @Insert suspend fun insert(value: SoundEntity): Long
    @Update suspend fun update(value: SoundEntity): Int
    @Query("SELECT * FROM sounds WHERE id = :id")
    suspend fun find(id: Long): SoundEntity?
    @Query("SELECT * FROM sounds ORDER BY id")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<SoundEntity>>
    @Query("DELETE FROM sounds WHERE id = :id")
    suspend fun delete(id: Long): Int
}

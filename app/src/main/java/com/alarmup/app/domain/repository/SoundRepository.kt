package com.alarmup.app.domain.repository

import com.alarmup.app.domain.model.*
import kotlinx.coroutines.flow.Flow

interface SoundRepository {
    fun observe(): Flow<List<Sound>>
    suspend fun toggleFavorite(id: Long)
    suspend fun import(document: SoundDocument, progress: (String, Long?, Long) -> Unit)
    suspend fun rename(id: Long, name: String)
    suspend fun delete(id: Long)
    suspend fun recover()
}

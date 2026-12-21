package com.alarmup.app.domain.repository

import com.alarmup.app.domain.model.*
import kotlinx.coroutines.flow.Flow

interface AlarmRepository {
    fun observe(): Flow<List<Alarm>>
    suspend fun <T> transaction(block: suspend AlarmRepository.() -> T): T
    suspend fun all(): List<Alarm>
    suspend fun get(id: Long): Alarm?
    suspend fun insert(draft: AlarmDraft, defaults: AppPreferences, source: Long? = null): Long
    suspend fun persist(alarm: Alarm, zone: String, reset: Boolean)
    suspend fun delete(id: Long)
    suspend fun due(at: Long): List<AlarmTrigger>
    suspend fun pending(id: Long): Pair<AlarmTrigger, String>?
    suspend fun reservations(): List<AlarmTrigger>
    suspend fun reserve(trigger: AlarmTrigger, zone: String)
    suspend fun writeSnooze(alarm: Alarm, zone: String)
    suspend fun sound(id: Long): String?
    suspend fun claim(trigger: AlarmTrigger): Boolean
    suspend fun orphans(): List<ActiveAlarm>
    suspend fun record(active: ActiveAlarm, type: HistoryEventType, reason: HistoryReason? = null)
}

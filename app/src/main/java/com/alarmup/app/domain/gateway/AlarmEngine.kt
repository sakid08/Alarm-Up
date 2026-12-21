package com.alarmup.app.domain.gateway

import com.alarmup.app.domain.model.*
import kotlinx.coroutines.flow.StateFlow

interface AlarmEngine {
    val active: StateFlow<ActiveAlarm?>
    val playbackWarning: StateFlow<Boolean>
    fun acknowledgePlaybackWarning()
    val blocked: StateFlow<Set<Long>>
    suspend fun save(original: Alarm?, draft: AlarmDraft): ChangeResult
    suspend fun enable(original: Alarm, enabled: Boolean): ChangeResult
    suspend fun duplicate(original: Alarm): ChangeResult
    suspend fun remove(original: Alarm): ChangeResult
    suspend fun reconcile(mode: Recovery = Recovery.NORMAL)
    suspend fun snooze(key: String)
    suspend fun cancelSnooze(trigger: AlarmTrigger)
    suspend fun stop(key: String)
}

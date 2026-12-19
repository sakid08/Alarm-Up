package com.alarmup.app.domain.usecase

import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.repository.AlarmRepository
import com.alarmup.app.domain.time.*
import java.time.*
import javax.inject.Inject
import javax.inject.Singleton

class DeleteAlarm @Inject constructor(
    private val repository: AlarmRepository,
    private val gateway: AlarmClockGateway,
) {
    suspend operator fun invoke(id: Long) {
        repository.transaction { delete(id) }
        TriggerKind.entries.forEach { gateway.cancel(id, it) }
    }
}

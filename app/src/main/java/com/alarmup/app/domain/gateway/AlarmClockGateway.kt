package com.alarmup.app.domain.gateway

import com.alarmup.app.domain.model.TriggerKind
import java.time.Instant

interface AlarmClockGateway {
    fun schedule(id: Long, kind: TriggerKind, revision: Long, at: Instant)
    fun cancel(id: Long, kind: TriggerKind)
}

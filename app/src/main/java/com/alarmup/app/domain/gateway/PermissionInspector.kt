package com.alarmup.app.domain.gateway

import com.alarmup.app.domain.model.PermissionFacts

interface PermissionInspector {
    fun inspect(): PermissionFacts
}

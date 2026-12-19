package com.alarmup.app.domain.gateway

interface PermissionChecker {
    fun canScheduleExactAlarms(): Boolean
    fun canPostNotifications(): Boolean
    fun canUseFullScreenIntent(): Boolean
}

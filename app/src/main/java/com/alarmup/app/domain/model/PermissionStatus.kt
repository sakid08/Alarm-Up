package com.alarmup.app.domain.model

enum class PermissionState { GRANTED, DENIED, MANUAL, UNAVAILABLE }
enum class PermissionAction { EXACT, REQUEST_NOTICE, NOTICE_SETTINGS, CHANNEL, FULL, APP, SOUND }

data class PermissionStatus(val state: PermissionState, val action: PermissionAction? = null)

data class PermissionFacts(
    val sdk: Int,
    val access: Access,
    val runtimeNotice: Boolean,
    val channelBlocked: Boolean,
    val restricted: Boolean?,
    val declared: Boolean,
    val serviceAvailable: Boolean,
    val muted: Boolean,
)

data class PermissionReport(
    val facts: PermissionFacts,
    val exact: PermissionStatus,
    val notice: PermissionStatus,
    val full: PermissionStatus,
) {
    val limited get() = !facts.access.notifications && !facts.access.fullScreen
}

data class PermissionPrompt(val action: PermissionAction?, val limited: Boolean, val contextual: Boolean,
    val missingExact: Boolean = false, val missingFull: Boolean = false)

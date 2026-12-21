package com.alarmup.app.domain.usecase

import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.model.PermissionAction.*
import com.alarmup.app.domain.model.PermissionState.*
import javax.inject.Inject

class GetPermissionStatus @Inject constructor() {
    operator fun invoke(f: PermissionFacts): PermissionReport {
        val granted = PermissionStatus(GRANTED)
        val exact = when {
            f.sdk < 31 || f.access.exact -> granted
            f.sdk <= 32 -> PermissionStatus(MANUAL, EXACT)
            else -> PermissionStatus(UNAVAILABLE)
        }
        val notice = when {
            f.access.notifications -> granted
            f.sdk >= 33 && !f.runtimeNotice -> PermissionStatus(DENIED, REQUEST_NOTICE)
            f.channelBlocked -> PermissionStatus(MANUAL, CHANNEL)
            else -> PermissionStatus(MANUAL, NOTICE_SETTINGS)
        }
        val full = when {
            f.sdk < 34 || f.access.fullScreen -> granted
            else -> PermissionStatus(MANUAL, FULL)
        }
        return PermissionReport(f, exact, notice, full)
    }
}

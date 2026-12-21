package com.alarmup.app.domain.usecase

import com.alarmup.app.domain.model.*
import javax.inject.Inject

class ResolvePermissionAction @Inject constructor() {
    fun contextual(report: PermissionReport, prefs: AppPreferences): PermissionPrompt? {
        val action = listOfNotNull(report.exact.action, report.notice.action, report.full.action)
            .firstOrNull { it.name !in prefs.explained && it.name !in prefs.attempted }
        if (action == null && !report.limited) return null
        return PermissionPrompt(action, report.limited, true, !report.facts.access.exact,
            !report.facts.access.fullScreen && PermissionAction.FULL.name !in prefs.explained)
    }

    fun voluntary(action: PermissionAction, report: PermissionReport) =
        PermissionPrompt(action, report.limited, false)
}

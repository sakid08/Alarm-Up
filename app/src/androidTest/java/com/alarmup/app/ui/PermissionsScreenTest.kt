package com.alarmup.app.ui

import android.app.AlarmManager
import android.app.NotificationManager
import android.os.Build
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.alarmup.app.MainActivity
import com.alarmup.app.R
import com.alarmup.app.domain.model.*
import com.alarmup.app.ui.screens.permissions.PermissionsViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PermissionsScreenTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun contextualDecisionRunsOnlyOnceAndManualReviewRemainsAvailable() {
        val host = compose.activity
        val vm = compose.runOnIdle { ViewModelProvider(host)[PermissionsViewModel::class.java] }
        val report = requireNotNull(vm.report.value)
        var count = 0
        compose.runOnIdle { vm.beforeSchedule { count++ } }
        compose.waitUntil(30_000) { vm.prompt.value != null || count > 0 }
        if (report.limited) assertTrue(vm.prompt.value!!.limited)
        compose.runOnIdle {
            vm.proceed()
            vm.proceed()
            assertEquals(1, count)
            vm.voluntary(PermissionAction.NOTICE_SETTINGS)
            assertFalse(vm.prompt.value!!.contextual)
            vm.dismiss()
        }
    }

    @Test fun currentSystemAccessAndVoluntaryRequest() {
        val host = compose.activity
        val vm = compose.runOnIdle { ViewModelProvider(host)[PermissionsViewModel::class.java] }
        val report = requireNotNull(vm.report.value)
        val api = Build.VERSION.SDK_INT
        val nm = host.getSystemService(NotificationManager::class.java)
        val am = host.getSystemService(AlarmManager::class.java)
        assertEquals(api, report.facts.sdk)
        assertEquals(api < 31 || am.canScheduleExactAlarms(), report.facts.access.exact)
        assertEquals(api < 34 || nm.canUseFullScreenIntent(), report.facts.access.fullScreen)
        assertTrue(report.facts.declared && report.facts.serviceAvailable)
        if (api == 33 && !report.facts.runtimeNotice) assertEquals(PermissionAction.REQUEST_NOTICE, report.notice.action)
        if (api in 31..32 && !report.facts.access.exact) assertEquals(PermissionAction.EXACT, report.exact.action)
        if (api >= 34 && !report.facts.access.fullScreen) assertEquals(PermissionAction.FULL, report.full.action)
        fun text(id: Int) = compose.onNodeWithText(host.getString(id))
        if (!report.facts.access.notifications || !report.facts.access.fullScreen || !report.facts.access.exact) {
            text(R.string.access_review).performClick()
        } else {
            text(R.string.settings).performScrollTo().performClick()
            text(R.string.permissions).performScrollTo().performClick()
        }
        text(R.string.access_exact).performScrollTo().assertIsDisplayed()
        text(R.string.access_service).performScrollTo().assertIsDisplayed()
        text(R.string.access_battery).performScrollTo().assertIsDisplayed()
        compose.runOnIdle { vm.voluntary(PermissionAction.APP) }
        text(R.string.cancel).performClick()
        compose.runOnIdle { assertNull(vm.prompt.value) }
    }
}

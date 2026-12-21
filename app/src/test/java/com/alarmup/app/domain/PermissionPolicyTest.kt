package com.alarmup.app.domain

import com.alarmup.app.domain.gateway.PermissionChecker
import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.model.PermissionAction.*
import com.alarmup.app.domain.model.PermissionState.*
import com.alarmup.app.domain.usecase.*
import org.junit.Assert.*
import org.junit.Test

class PermissionPolicyTest {
    private val status = GetPermissionStatus()
    private val policy = ResolvePermissionAction()
    private class Fake(val api: Int, val mask: Int) : PermissionChecker {
        override fun canScheduleExactAlarms() = api < 31 || mask and 1 != 0
        override fun canPostNotifications() = mask and 2 != 0
        override fun canUseFullScreenIntent() = api < 34 || mask and 4 != 0
        fun facts() = PermissionFacts(api,
            Access(canScheduleExactAlarms(), canPostNotifications(), canUseFullScreenIntent()),
            api < 33 || canPostNotifications(), false, if (api >= 28) false else null, true, true, false)
    }

    @Test fun matrixFromMinimumToTarget() {
        for (api in 26..37) for (mask in 0..7) {
            val f = Fake(api, mask).facts()
            val r = status(f)
            assertEquals(f.access.exact, r.exact.state == GRANTED)
            assertEquals(f.access.notifications, r.notice.state == GRANTED)
            assertEquals(f.access.fullScreen, r.full.state == GRANTED)
            assertEquals(api in 31..32 && !f.access.exact, r.exact.action == EXACT)
            assertEquals(api >= 33 && !f.access.notifications, r.notice.action == REQUEST_NOTICE)
            assertEquals(api >= 34 && !f.access.fullScreen, r.full.action == FULL)
            assertEquals(!f.access.notifications && !f.access.fullScreen, r.limited)
        }
    }

    @Test fun api33ChannelAndRuntimeAreIndependent() {
        val f = Fake(33, 1).facts()
        assertEquals(REQUEST_NOTICE, status(f).notice.action)
        assertEquals(CHANNEL, status(f.copy(runtimeNotice = true, channelBlocked = true)).notice.action)
        assertEquals(NOTICE_SETTINGS, status(f.copy(runtimeNotice = true)).notice.action)
        assertEquals(UNAVAILABLE, status(Fake(33, 0).facts()).exact.state)
    }

    @Test fun explanationDoesNotBlockVoluntaryRequests() {
        val r = status(Fake(33, 1).facts())
        val prefs = AppPreferences(explained = setOf(REQUEST_NOTICE.name), attempted = setOf(REQUEST_NOTICE.name))
        assertNull(policy.contextual(r, prefs))
        assertEquals(REQUEST_NOTICE, policy.voluntary(REQUEST_NOTICE, r).action)
        assertEquals(DENIED, r.notice.state)
    }

    @Test fun simultaneousDenialAlwaysWarnsWithoutRepeatingRequests() {
        for (api in 34..37) {
            val r = status(Fake(api, 1).facts())
            val first = policy.contextual(r, AppPreferences())!!
            assertTrue(first.limited && first.missingFull)
            assertEquals(REQUEST_NOTICE, first.action)
            val next = policy.contextual(r, AppPreferences(explained = setOf(REQUEST_NOTICE.name, FULL.name)))!!
            assertTrue(next.limited)
            assertNull(next.action)
        }
    }

    @Test fun specialAccessBeforeNoticeOnAndroid12() {
        for (api in 31..32) assertEquals(EXACT, policy.contextual(status(Fake(api, 0).facts()), AppPreferences())?.action)
    }
}

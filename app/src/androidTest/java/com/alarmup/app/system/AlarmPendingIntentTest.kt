package com.alarmup.app.system

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.alarmup.app.domain.model.TriggerKind.*
import com.alarmup.app.system.scheduler.AlarmPendingIntentFactory
import org.junit.Assert.*
import org.junit.Test

class AlarmPendingIntentTest {
    @Test fun identityDependsOnIdAndKindOnly() {
        val factory = AlarmPendingIntentFactory(ApplicationProvider.getApplicationContext<Context>())
        val regular = requireNotNull(factory.alarm(-1, REGULAR, 1, 1000))
        val snooze = requireNotNull(factory.alarm(-1, SNOOZE, 1, 1000))
        val other = requireNotNull(factory.alarm(-2, REGULAR, 1, 1000))
        try {
            assertNotEquals(regular, snooze)
            assertNotEquals(regular, other)
            assertEquals(regular, factory.alarm(-1, REGULAR, 4, 4000))
        } finally {
            regular.cancel()
            snooze.cancel()
            other.cancel()
        }
        assertNull(factory.alarm(-1, REGULAR, lookup = true))
    }
}

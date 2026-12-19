package com.alarmup.app.preferences

import com.alarmup.app.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class AppPreferencesTest {
    @Test fun defaultsMatchApprovedValues() {
        assertEquals(
            AppPreferences(ThemeMode.SYSTEM, Accent.BLUE, Accent.PURPLE, VibrationIntensity.NORMAL,
                20, 100, null, true, 10, 3, false, 30),
            AppPreferences(),
        )
        assertEquals(8, Accent.entries.size)
        assertTrue(Accent.LIME in Accent.entries)
    }

    @Test fun volumeBoundaries() {
        AppPreferences(initialVolume = 0, maxVolume = 0)
        AppPreferences(initialVolume = 100, maxVolume = 100)
        assertThrows(IllegalArgumentException::class.java) { AppPreferences(maxVolume = 19) }
        assertThrows(IllegalArgumentException::class.java) { AppPreferences(initialVolume = -1) }
        assertThrows(IllegalArgumentException::class.java) { AppPreferences(maxVolume = 101) }
    }
}

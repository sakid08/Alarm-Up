package com.alarmup.app.domain

import com.alarmup.app.domain.model.SoundNames
import org.junit.Assert.*
import org.junit.Test

class SoundNamesTest {
    @Test fun normalizedNames() {
        assertEquals("Café", SoundNames.normalize(" Cafe\u0301.MP3 "))
        assertNull(SoundNames.normalize(" \n "))
        assertNull(SoundNames.normalize("a\nb"))
        assertEquals("Audio", SoundNames.normalize("Audio.bin", imported = true))
        assertEquals("Día. Dos", SoundNames.normalize("Día. Dos"))
        val full = "🎵".repeat(100)
        assertNull(SoundNames.normalize(full + "A"))
        assertEquals(full, SoundNames.normalize(full + "A.wav", true))
    }
}

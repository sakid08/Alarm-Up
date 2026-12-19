package com.alarmup.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.alarmup.app.domain.model.Accent
import com.alarmup.app.ui.theme.alarmColors
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    @Test fun foregroundsMeetTextContrast() {
        for (dark in listOf(false, true)) {
            for (accent in Accent.entries) {
                with(alarmColors(dark, accent)) {
                    fun checkPair(background: Color, text: Color) {
                        val a = background.luminance()
                        val b = text.luminance()
                        val contrast = (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
                        assertTrue("$accent dark=$dark contrast=$contrast", contrast >= 4.5)
                    }
                    checkPair(primary, onPrimary)
                    checkPair(secondary, onSecondary)
                    checkPair(tertiary, onTertiary)
                    checkPair(primaryContainer, onPrimaryContainer)
                    checkPair(secondaryContainer, onSecondaryContainer)
                    checkPair(tertiaryContainer, onTertiaryContainer)
                    checkPair(surface, onSurface)
                    checkPair(surface, primary)
                }
            }
        }
    }
}

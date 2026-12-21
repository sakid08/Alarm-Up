package com.alarmup.app.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.alarmup.app.domain.model.Sound
import com.alarmup.app.ui.screens.sounds.*
import com.alarmup.app.ui.theme.AlarmUpTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SoundsScreenTest {
    @get:Rule val rule = createComposeRule()

    @Test fun menuUsesIdentityAndRequiresConfirmation() {
        var removed = 0L
        var renamed = ""
        val state = SoundsUiState(listOf(Sound(5, "Tono", "WAV", 2000, true)))
        rule.setContent {
            AlarmUpTheme {
                SoundContent(state, {}, {}, {}, {}, { _, name -> renamed = name }, { removed = it })
            }
        }
        rule.onNodeWithContentDescription("Opciones de Tono").performClick()
        rule.onNodeWithText("Renombrar").performClick()
        rule.onNode(hasSetTextAction()).performTextReplacement("Otro")
        rule.onNodeWithText("Guardar").performClick()
        rule.runOnIdle { assertEquals("Otro", renamed) }
        rule.onNodeWithContentDescription("Opciones de Tono").performClick()
        rule.onNodeWithText("Eliminar").performClick()
        rule.runOnIdle { assertEquals(0L, removed) }
        rule.onAllNodesWithText("Eliminar").filterToOne(hasClickAction()).performClick()
        rule.runOnIdle { assertEquals(5L, removed) }
    }
}

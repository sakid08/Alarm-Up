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

    @Test fun unavailableFavoriteShowsMetadata() {
        var tapped = 0L
        val row = Sound(7, "Café", "FLAC", 65000, false, true, 1500000, 1700000000000)
        rule.setContent {
            AlarmUpTheme {
                SoundContent(SoundsUiState(listOf(row)), {}, {}, {}, {}, { _, _ -> }, {}, { tapped = it }, {})
            }
        }
        rule.onNodeWithContentDescription("Favorito · Café").assertIsOn().performClick()
        rule.runOnIdle { assertEquals(7L, tapped) }
        rule.onNodeWithContentDescription("Opciones de Café").performClick()
        rule.onNodeWithText("Información").performClick()
        rule.onNodeWithText("Formato · FLAC").assertExists()
        rule.onNodeWithText("Duración · 1:05.000").assertExists()
        rule.onNodeWithText(" MB", substring = true).assertExists()
        rule.onNodeWithText("Importado el", substring = true).assertExists()
        rule.onNodeWithText("En favoritos").assertExists()
        rule.onAllNodesWithText("Archivo no disponible").assertCountEquals(2)
        rule.onNodeWithText("Aceptar").performClick()
    }

    @Test fun menuUsesIdentityAndRequiresConfirmation() {
        var removed = 0L
        var renamed = ""
        val state = SoundsUiState(listOf(Sound(5, "Tono", "WAV", 2000, true)))
        rule.setContent {
            AlarmUpTheme {
                SoundContent(state, {}, {}, {}, {}, { _, name -> renamed = name }, { removed = it }, {}, {})
            }
        }
        rule.onNodeWithContentDescription("Opciones de Tono").performClick()
        rule.onNodeWithText("Renombrar").performClick()
        rule.onNode(hasSetTextAction() and hasText("Nombre")).performTextReplacement("Otro")
        rule.onNodeWithText("Guardar").performClick()
        rule.runOnIdle { assertEquals("Otro", renamed) }
        rule.onNodeWithContentDescription("Opciones de Tono").performClick()
        rule.onNodeWithText("Eliminar").performClick()
        rule.runOnIdle { assertEquals(0L, removed) }
        rule.onAllNodesWithText("Eliminar").filterToOne(hasClickAction()).performClick()
        rule.runOnIdle { assertEquals(5L, removed) }
    }
}

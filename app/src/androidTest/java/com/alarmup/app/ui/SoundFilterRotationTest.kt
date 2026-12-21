package com.alarmup.app.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.alarmup.app.MainActivity
import org.junit.Rule
import org.junit.Test

class SoundFilterRotationTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun filtersSurviveActivityRecreation() {
        fun openSounds() {
            rule.onNode(hasText("Sonidos") and hasClickAction()).performScrollTo().performClick()
            rule.waitForIdle()
        }
        openSounds()
        rule.onNodeWithText("Favoritos").performClick()
        rule.onNodeWithText("Marca la estrella", substring = true).assertExists()
        rule.onNode(hasSetTextAction()).performTextInput("Bogotá")
        rule.onNodeWithText("Ningún sonido", substring = true).assertExists()
        rule.activityRule.scenario.recreate()
        openSounds()
        rule.onNodeWithText("Favoritos").assertIsSelected()
        rule.onNode(hasSetTextAction()).assertTextContains("Bogotá")
        rule.onNodeWithContentDescription("Borrar búsqueda").performClick()
        rule.onNodeWithText("Todos").performClick()
        rule.onNodeWithText("Aún no tienes sonidos").assertExists()
    }
}

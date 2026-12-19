package com.alarmup.app.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.alarmup.app.MainActivity
import com.alarmup.app.R
import org.junit.Rule
import org.junit.Test

class AlarmEditorTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun discardDoesNotScheduleAndAdvancedControlsAreHidden() {
        fun label(id: Int) = compose.activity.getString(id)
        compose.onNodeWithContentDescription(label(R.string.add)).performClick()
        compose.onNodeWithText(label(R.string.advanced)).assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextInput("Prueba local")
        compose.onNodeWithText(label(R.string.cancel)).performScrollTo().performClick()
        compose.onNodeWithText(label(R.string.discard)).performClick()
        compose.onNodeWithText("Prueba local").assertDoesNotExist()
    }
}

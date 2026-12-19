package com.alarmup.app.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.alarmup.app.MainActivity
import com.alarmup.app.R
import com.alarmup.app.ui.navigation.AppDestination
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun tab(page: AppDestination) = compose.onNode(
        hasText(compose.activity.getString(page.title)) and hasClickAction()
    )

    @Test fun opensOnAlarmsAndSupportsSwipe() {
        tab(AppDestination.Home).assertIsSelected()
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.waitForIdle()
        tab(AppDestination.Sounds).assertIsSelected()
    }

    @Test fun tabsAndSettingsRoundTrip() {
        AppDestination.tabs.forEach { page ->
            tab(page).performScrollTo().performClick()
            compose.waitForIdle()
            tab(page).assertIsSelected()
        }
        AppDestination.settings.forEach { page ->
            val name = compose.activity.getString(page.title)
            compose.onNodeWithText(name).performScrollTo().performClick()
            compose.onNodeWithText(name).assertIsDisplayed()
            compose.onNodeWithContentDescription(compose.activity.getString(R.string.back)).performClick()
            compose.waitForIdle()
            tab(AppDestination.Settings).assertIsSelected()
        }
    }
}

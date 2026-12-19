package com.alarmup.app.navigation

import com.alarmup.app.ui.navigation.AppDestination
import org.junit.Assert.*
import org.junit.Test

class AppDestinationTest {
    @Test fun destinationsHaveOneParent() {
        val tabs = AppDestination.tabs
        val subpages = AppDestination.settings
        assertEquals(5, tabs.size)
        assertEquals(5, subpages.size)
        assertEquals(AppDestination.Home, tabs.first())
        assertEquals(AppDestination.entries.toSet(), (tabs + subpages).toSet())
    }
}

package com.v2ray.ang.ui.bento

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class BentoNavigationUiTest {

    @Test
    fun landingTabUsesConfigsForImportsAndHomeOtherwise() {
        assertEquals(MainTab.Configs, landingTab(refreshAfterImport = true))
        assertEquals(MainTab.Home, landingTab(refreshAfterImport = false))
    }

    @Test
    fun nextMainTabAppliesLandingRules() {
        // Notification or launcher tap on an existing task: no tab extra and no refresh goes Home.
        assertEquals(MainTab.Home, nextMainTab(MainTab.Configs, requestedTab = null, refreshAfterImport = false, resetToHome = true))
        // Scanner and refresh-after-import always land on Configs.
        assertEquals(MainTab.Configs, nextMainTab(MainTab.Home, requestedTab = null, refreshAfterImport = true, resetToHome = true))
        assertEquals(MainTab.Configs, nextMainTab(MainTab.Home, requestedTab = BentoNavigator.MAIN_TAB_CONFIGS, refreshAfterImport = false, resetToHome = true))
        // Explicit dock/back-stack requests win; initial creation keeps its restored tab absent a request.
        assertEquals(MainTab.Home, nextMainTab(MainTab.Configs, requestedTab = BentoNavigator.MAIN_TAB_HOME, refreshAfterImport = false, resetToHome = true))
        assertEquals(MainTab.Configs, nextMainTab(MainTab.Configs, requestedTab = null, refreshAfterImport = false, resetToHome = false))
        assertEquals(MainTab.Configs, nextMainTab(MainTab.Configs, requestedTab = null, refreshAfterImport = true, resetToHome = false))
    }

    @Test
    fun onlyHomeAndConfigsMapToMainTab() {
        assertEquals(MainTab.Home, BentoDestination.Home.toMainTab())
        assertEquals(MainTab.Configs, BentoDestination.Configs.toMainTab())
        for (destination in BentoDestination.entries.filter { it != BentoDestination.Home && it != BentoDestination.Configs }) {
            assertNull(destination.toMainTab(), destination.name)
        }
    }
}

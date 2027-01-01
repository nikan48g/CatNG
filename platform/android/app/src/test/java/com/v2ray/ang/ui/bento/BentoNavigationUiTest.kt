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
    fun onlyHomeAndConfigsMapToMainTab() {
        assertEquals(MainTab.Home, BentoDestination.Home.toMainTab())
        assertEquals(MainTab.Configs, BentoDestination.Configs.toMainTab())
        for (destination in BentoDestination.entries.filter { it != BentoDestination.Home && it != BentoDestination.Configs }) {
            assertNull(destination.toMainTab(), destination.name)
        }
    }
}

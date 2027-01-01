package com.v2ray.ang.ui.bento

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class BentoNavigationTest {

    @Test
    fun defaultRoundTripsAndKeepsHomeFirstSettingsLast() {
        val expected = listOf(
            BentoDestination.Home,
            BentoDestination.Configs,
            BentoDestination.Resolvers,
            BentoDestination.Thefeed,
            BentoDestination.Settings,
        )
        assertEquals(expected, BentoNav.DEFAULT)
        assertEquals(expected, BentoNav.parse(null))
        assertEquals(expected, BentoNav.parse(""))
        assertEquals(expected, BentoNav.parse(BentoNav.encode(expected)))

        val reordered = BentoNav.parse("Settings,Resolvers,Configs")
        assertEquals(
            listOf(
                BentoDestination.Home,
                BentoDestination.Resolvers,
                BentoDestination.Configs,
                BentoDestination.Settings,
            ),
            reordered,
        )
        assertEquals(BentoDestination.Home, reordered.first())
        assertEquals(BentoDestination.Settings, reordered.last())
    }

    @Test
    fun unknownDuplicateAndBlankValuesAreDropped() {
        assertEquals(
            listOf(
                BentoDestination.Home,
                BentoDestination.Configs,
                BentoDestination.Resolvers,
                BentoDestination.Thefeed,
                BentoDestination.Settings,
            ),
            BentoNav.parse(" Configs , Configs , Unknown , Resolvers , , Thefeed "),
        )
        assertEquals(
            listOf(BentoDestination.Home, BentoDestination.Settings),
            BentoNav.normalize(emptyList()),
        )
        assertEquals(
            listOf(BentoDestination.Home, BentoDestination.Settings),
            BentoNav.parse("Home,Home,Settings"),
        )
    }

    @Test
    fun missingFixedTabsAreAddedAndOverflowDropsLastOptional() {
        val parsed = BentoNav.parse("Resolvers,Thefeed,PerApp,Routing,Subscriptions")
        assertEquals(
            listOf(
                BentoDestination.Home,
                BentoDestination.Resolvers,
                BentoDestination.Thefeed,
                BentoDestination.PerApp,
                BentoDestination.Settings,
            ),
            parsed,
        )
        assertEquals(5, parsed.size)
        assertEquals(
            listOf(
                BentoDestination.Home,
                BentoDestination.Configs,
                BentoDestination.Resolvers,
                BentoDestination.Settings,
            ),
            BentoNav.normalize(listOf(BentoDestination.Configs, BentoDestination.Resolvers)),
        )
    }

    @Test
    fun emptyOrInvalidInputFallsBackToDefault() {
        assertEquals(BentoNav.DEFAULT, BentoNav.parse(null))
        assertEquals(BentoNav.DEFAULT, BentoNav.parse("   "))
        assertEquals(BentoNav.DEFAULT, BentoNav.parse("Nope,AlsoNope"))
        assertEquals(BentoNav.DEFAULT, BentoNav.normalize(BentoNav.DEFAULT))
    }
}

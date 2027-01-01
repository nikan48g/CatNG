package com.v2ray.ang.ui.mobile.settings

import com.v2ray.ang.ui.bento.BentoTileSize
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SettingsTileDefaultsTest {

    @Test
    fun entriesAreUniqueWithNonBlankKeysAndAllowedSizes() {
        val entries = SettingsTileDefaults.entries
        assertTrue(entries.isNotEmpty())
        assertEquals(entries.size, entries.map { it.key }.toSet().size)
        entries.forEach { entry ->
            assertTrue(entry.key.isNotBlank())
            assertTrue(
                entry.size == BentoTileSize.Small ||
                    entry.size == BentoTileSize.Wide ||
                    entry.size == BentoTileSize.Tall,
                entry.key,
            )
        }
    }

    @Test
    fun defaultsIncludeEverySettingsAndShortcutTile() {
        val expected = setOf(
            "ui", "vpn", "core", "observatory", "advanced", "mode",
            "subscriptions", "routing", "per-app", "resolvers", "thefeed",
            "user-assets", "logcat", "check-update", "backup-restore", "about",
            "navigation",
        )
        assertEquals(expected, SettingsTileDefaults.keys().toSet())
        assertEquals(expected, SettingsTileDefaults.entries.map { it.key }.toSet())
    }
}

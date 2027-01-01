package com.v2ray.ang.ui.bento

import androidx.compose.ui.graphics.Color
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BentoThemeTest {

    @Test
    fun brandPaletteRespectsDarkAndAccentOverride() {
        val dark = BentoPalettes.brand(true)
        val light = BentoPalettes.brand(false)
        assertTrue(dark.dark)
        assertFalse(light.dark)
        assertNotEquals(dark.ground, light.ground)
        assertNotEquals(dark.ink, light.ink)

        val accent = Color(0xFF00AA88)
        val overridden = BentoPalettes.brand(true, accent = accent)
        assertEquals(accent, overridden.lime)
        assertEquals(overridden, overridden.copy())
        assertFalse(overridden.lime == dark.lime)
    }

    @Test
    fun pingColorThresholdsMatchClasses() {
        val colors = BentoPalettes.brand(true)
        assertEquals(colors.good, colors.pingColor(100))
        assertEquals(colors.mid, colors.pingColor(500))
        assertEquals(colors.bad, colors.pingColor(900))
        assertEquals(colors.bad, colors.pingColor(0))
        assertEquals(colors.good, colors.pingColor(299))
        assertEquals(colors.mid, colors.pingColor(300))
        assertEquals(colors.mid, colors.pingColor(799))
        assertEquals(colors.bad, colors.pingColor(800))
    }
}

package com.v2ray.ang.ui.bento

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class BentoHomeSelectionTest {

    @Test
    fun sessionTimeUsesMinutesBelowAnHourAndHoursAbove() {
        assertEquals("00:00", formatSessionTime(0))
        assertEquals("00:07", formatSessionTime(7))
        assertEquals("00:59", formatSessionTime(59))
        assertEquals("01:00", formatSessionTime(60))
        assertEquals("59:59", formatSessionTime(3_599))
        assertEquals("1:00:00", formatSessionTime(3_600))
        assertEquals("1:01:01", formatSessionTime(3_661))
        assertEquals("23:59:59", formatSessionTime(86_399))
        assertEquals("25:00:00", formatSessionTime(90_000))
    }

    @Test
    fun coreLabelNamesEachScene() {
        assertEquals("CatNG", coreLabel(CoreScene.Idle))
        assertEquals("Xray", coreLabel(CoreScene.Xray))
        assertEquals("Aether", coreLabel(CoreScene.Aether))
        assertEquals("UAC", coreLabel(CoreScene.Uac))
        assertEquals("DNS", coreLabel(CoreScene.Dns))
    }
}

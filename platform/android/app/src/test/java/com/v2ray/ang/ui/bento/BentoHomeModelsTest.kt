package com.v2ray.ang.ui.bento

import com.v2ray.ang.dto.ConnectionTestResult
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.ui.mobile.main.component.ServerRowUiModel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BentoHomeModelsTest {

    private fun row(guid: String, ping: Long, detail: String = "$guid-detail") = ServerRowUiModel(
        guid = guid,
        profile = ProfileItem.create(EConfigType.VLESS).apply {
            remarks = guid
            description = detail
        },
        remarks = guid,
        statistics = detail,
        typeDescription = "VLESS / tcp",
        testDelayMillis = ping,
        subscriptionBadge = "",
    )

    @Test
    fun fastestPicksExcludesSelectedAndInvalidSortsAndLimits() {
        val rows = listOf(
            row("a", 300),
            row("b", 100),
            row("c", 0),
            row("d", -1),
            row("e", 50),
            row("f", 200),
        )
        val picks = fastestPicks(rows, selectedGuid = "b", limit = 3)
        assertEquals(listOf("e", "f", "a"), picks.map { it.guid })
        assertEquals(listOf(50L, 200L, 300L), picks.map { it.pingMs })
        assertEquals("e-detail", picks.first().detail)
        assertEquals("e", picks.first().remarks)
        assertEquals(emptyList<BentoPick>(), fastestPicks(emptyList(), null))
        assertEquals(listOf("e", "b"), fastestPicks(rows, selectedGuid = null, limit = 2).map { it.guid })
    }

    @Test
    fun autoEligibilityRejectsAetherUacAndDnsProfiles() {
        val standard = listOf(
            ProfileItem.create(EConfigType.VLESS),
            ProfileItem.create(EConfigType.VMESS),
            ProfileItem.create(EConfigType.TROJAN),
        )
        assertTrue(isAutoEligible(standard))
        assertTrue(isAutoEligible(emptyList()))

        for (type in listOf(
            EConfigType.AETHER,
            EConfigType.UAC_XRAY,
            EConfigType.UAC_TOR,
            EConfigType.UAC_POW,
            EConfigType.UAC_DIRECT,
            EConfigType.MASTERDNS,
            EConfigType.STORMDNS,
            EConfigType.COTTENDNS,
            EConfigType.SOAR,
        )) {
            assertFalse(isAutoEligible(listOf(ProfileItem.create(EConfigType.VLESS), ProfileItem.create(type))), type.name)
        }
    }

    @Test
    fun homeSceneStateMapsRunningStatuses() {
        assertEquals(SceneState.Idle, homeSceneState(false, MainStatus.Disconnected))
        assertEquals(SceneState.Idle, homeSceneState(false, MainStatus.Connected))
        assertEquals(SceneState.Idle, homeSceneState(false, MainStatus.Connecting("wait")))
        assertEquals(SceneState.Connecting, homeSceneState(true, MainStatus.Connecting("wait")))
        assertEquals(SceneState.Connected, homeSceneState(true, MainStatus.Connected))
        assertEquals(SceneState.Connected, homeSceneState(true, MainStatus.Testing))
        assertEquals(SceneState.Connected, homeSceneState(true, MainStatus.TestProgress("1 / 2")))
        assertEquals(
            SceneState.Connected,
            homeSceneState(true, MainStatus.ConnectionTest(ConnectionTestResult(delayMillis = 120))),
        )
    }
}

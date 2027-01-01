package com.v2ray.ang.ui.bento

import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CoreSceneTest {

    @Test
    fun everyConfigTypeMapsToItsCoreScene() {
        val expected = mapOf(
            EConfigType.VMESS to CoreScene.Xray,
            EConfigType.CUSTOM to CoreScene.Xray,
            EConfigType.SHADOWSOCKS to CoreScene.Xray,
            EConfigType.SOCKS to CoreScene.Xray,
            EConfigType.VLESS to CoreScene.Xray,
            EConfigType.TROJAN to CoreScene.Xray,
            EConfigType.WIREGUARD to CoreScene.Xray,
            EConfigType.HYSTERIA2 to CoreScene.Xray,
            EConfigType.HYSTERIA to CoreScene.Xray,
            EConfigType.HTTP to CoreScene.Xray,
            EConfigType.MASQUE to CoreScene.Xray,
            EConfigType.AETHER to CoreScene.Aether,
            EConfigType.MASTERDNS to CoreScene.Dns,
            EConfigType.STORMDNS to CoreScene.Dns,
            EConfigType.COTTENDNS to CoreScene.Dns,
            EConfigType.SOAR to CoreScene.Dns,
            EConfigType.UAC_XRAY to CoreScene.Uac,
            EConfigType.UAC_TOR to CoreScene.Uac,
            EConfigType.UAC_POW to CoreScene.Uac,
            EConfigType.UAC_DIRECT to CoreScene.Uac,
            EConfigType.POLICYGROUP to CoreScene.Xray,
            EConfigType.PROXYCHAIN to CoreScene.Xray,
            EConfigType.CUSTOM_OUTBOUND to CoreScene.Xray,
        )
        assertEquals(EConfigType.entries.toSet(), expected.keys)
        expected.forEach { (type, scene) ->
            assertEquals(scene, coreSceneFor(ProfileItem.create(type)), type.name)
        }
        assertEquals(CoreScene.Idle, coreSceneFor(null))
    }
}

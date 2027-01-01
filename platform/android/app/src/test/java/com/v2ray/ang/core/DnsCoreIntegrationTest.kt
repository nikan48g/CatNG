package com.v2ray.ang.core

import com.tencent.mmkv.MMKV
import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.enums.CoreResolvedType
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.ui.mobile.server.ProxyChainProblem
import com.v2ray.ang.ui.mobile.server.hasSecondDnsMember
import com.v2ray.ang.ui.mobile.server.proxyChainProblem
import com.v2ray.ang.dto.ByName
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.mockito.MockMakers
import org.mockito.Mockito
import org.mockito.Mockito.mockStatic
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever

class DnsCoreIntegrationTest {

    private val storm = ProfileItem.create(EConfigType.STORMDNS).apply {
        remarks = "storm"
        server = "example.com"
        dnsOptions = DnsProfileOptions(domains = "example.com", encryptionKey = "secret").normalized().toJson()
    }
    private val storm2 = storm.copy(remarks = "storm-2")
    private val otherKey = storm.copy(remarks = "storm-other", dnsOptions = DnsProfileOptions(domains = "example.com", encryptionKey = "other").normalized().toJson())
    private val vless = ProfileItem.create(EConfigType.VLESS).apply {
        remarks = "vless"; server = "1.2.3.4"; serverPort = "443"
    }

    @Test
    fun `outbound of a dns profile is socks to the local engine port`() {
        val outbound = CoreOutboundBuilder.convert(storm)
        assertNotNull(outbound)
        assertEquals("socks", outbound!!.protocol)
        assertEquals("127.0.0.1", outbound.settings?.address)
        assertEquals(10820, outbound.settings?.port)
        EConfigType.entries.filter { it.value in 501..504 }.forEach { type ->
            val profile = storm.copy(configType = type)
            val built = CoreOutboundBuilder.convert(profile)
            assertEquals(10820, built?.settings?.port, type.name)
        }
    }

    @Test
    fun `dns profiles take part in chains routing and groups`() {
        assertTrue(CoreConfigContextBuilder.takesAsHop(storm))
        assertTrue(CoreConfigContextBuilder.hasServerAddress(storm.copy(server = null)))
        assertTrue(CoreConfigContextBuilder.takesAsRoutingTarget(storm))
        assertFalse(CoreConfigContextBuilder.isChained(com.v2ray.ang.dto.entities.ProfileEntry("storm", storm)))

        // A policy group keeps one DNS core per settings; members with other settings are left out.
        val members = listOf(storm, storm2, otherKey, vless)
        val (kept, leftOut) = CoreConfigContextBuilder.withOneAetherProfile(members) { it }
        assertEquals(listOf(storm, storm2, vless), kept)
        assertEquals(listOf(otherKey), leftOut)

        // Chains accept one DNS member and report a second one.
        val stores = listOf(storm, storm2, otherKey).associateBy { it.remarks }
        fun find(name: String, takes: (ProfileItem) -> Boolean): ByName<ProfileItem> {
            val found = stores.values.filter { it.remarks == name && takes(it) }
            return when (found.size) {
                0 -> ByName.None
                1 -> ByName.One(found[0])
                else -> ByName.Several
            }
        }
        assertNull(proxyChainProblem(listOf("vless", "storm")) { name, takes ->
            if (name == "vless") ByName.One(vless) else find(name, takes)
        })
        assertEquals(ProxyChainProblem.SecondDns, proxyChainProblem(listOf("storm", "storm-other")) { name, takes -> find(name, takes) })
        assertTrue(hasSecondDnsMember(listOf(EConfigType.STORMDNS, EConfigType.SOAR)))
        assertFalse(hasSecondDnsMember(listOf(EConfigType.STORMDNS, EConfigType.VLESS)))
    }

    @Test
    fun `dns delay tester routes by live session core key`() {
        val core = DnsCore.of(storm)
        assertEquals(DnsDelayTester.Route.NEW_TUNNEL, DnsDelayTester.route("storm", core, "storm", null))
        assertEquals(
            DnsDelayTester.Route.ACTIVE_SESSION,
            DnsDelayTester.route("storm", core, "storm", DnsDelayTester.LiveSession(core.key, true)),
        )
        assertEquals(
            DnsDelayTester.Route.NOT_READY,
            DnsDelayTester.route("storm", core, "storm", DnsDelayTester.LiveSession(core.key, false)),
        )
        assertEquals(
            DnsDelayTester.Route.SKIP,
            DnsDelayTester.route("storm", core, "storm", DnsDelayTester.LiveSession("other-key", true)),
        )
        // Without /proc environment data the selected profile stands in for the running core.
        assertEquals(
            DnsDelayTester.Route.ACTIVE_SESSION,
            DnsDelayTester.route("storm", core, "storm", DnsDelayTester.LiveSession(null, true)),
        )
        assertEquals(
            DnsDelayTester.Route.NOT_READY,
            DnsDelayTester.route("storm", core, "storm", DnsDelayTester.LiveSession(null, false)),
        )
        assertEquals(
            DnsDelayTester.Route.SKIP,
            DnsDelayTester.route("storm", core, "other", DnsDelayTester.LiveSession(null, true)),
        )
    }

    companion object {
        private val settings: MMKV = Mockito.mock(MMKV::class.java, Mockito.withSettings().mockMaker(MockMakers.SUBCLASS))

        @BeforeAll
        @JvmStatic
        fun initializeSettingsStorage() {
            mockStatic(MMKV::class.java).use {
                it.`when`<MMKV> { MMKV.mmkvWithID("SETTING", MMKV.MULTI_PROCESS_MODE) }.thenReturn(settings)
                MmkvManager.decodeSettingsBool("test-initialize", false)
            }
            whenever(settings.decodeBool(any(), any())).thenAnswer { it.getArgument<Boolean>(1) }
            whenever(settings.decodeString(any(), any<String>())).thenAnswer { it.getArgument<String?>(1) }
        }
    }
}

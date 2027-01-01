package com.v2ray.ang.core

import com.v2ray.ang.dto.CoreConfigContext
import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.dto.entities.ProfileEntry
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.CoreResolvedType
import com.v2ray.ang.enums.EConfigType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Base64

class DnsDependencyTest {

    private fun dnsProfile(
        type: EConfigType,
        remarks: String,
        domains: String = "example.com",
        key: String = "secret",
    ) = ProfileItem.create(type).apply {
        this.remarks = remarks
        server = domains.substringBefore(',')
        dnsOptions = DnsProfileOptions(domains = domains, encryptionKey = key).normalized().toJson()
    }

    private val storm = dnsProfile(EConfigType.STORMDNS, "storm")
    private val stormAgain = dnsProfile(EConfigType.STORMDNS, "storm copy")
    private val stormOtherKey = dnsProfile(EConfigType.STORMDNS, "storm other", key = "other")
    private val cotten = dnsProfile(EConfigType.COTTENDNS, "cotten")
    private val soar = dnsProfile(EConfigType.SOAR, "soar", key = Base64.getEncoder().encodeToString(ByteArray(32) { 3 }))
    private val vless = ProfileItem.create(EConfigType.VLESS).apply {
        remarks = "vless"; server = "1.2.3.4"; serverPort = "443"
    }

    private fun outbound(tag: String, type: CoreResolvedType, vararg profiles: ProfileItem) =
        profiles.map { ProfileEntry(it.remarks, it) }.let { CoreConfigContext.ResolvedOutbound(tag, it.first(), it, type) }

    @Test
    fun `a configuration without dns engines needs no dns core`() {
        assertEquals(DnsDependency.None, DnsDependency.of(emptyList()))
        assertEquals(DnsDependency.None, DnsDependency.of(listOf(outbound("proxy", CoreResolvedType.NORMAL, vless))))
    }

    @Test
    fun `a dns profile is a single core and equal settings are the same core`() {
        assertEquals(DnsDependency.Single(DnsCore.of(storm)), DnsDependency.of(listOf(outbound("proxy", CoreResolvedType.NORMAL, storm))))
        // Same settings under another name are one core.
        assertEquals(DnsDependency.Single(DnsCore.of(storm)), DnsDependency.of(listOf(outbound("proxy", CoreResolvedType.NORMAL, stormAgain))))
        // A different engine, key or port is another core.
        assertEquals(DnsDependency.Conflicting, DnsDependency.of(listOf(
            outbound("proxy", CoreResolvedType.NORMAL, storm),
            outbound("target", CoreResolvedType.NORMAL, stormOtherKey),
        )))
        assertEquals(DnsDependency.Conflicting, DnsDependency.of(listOf(
            outbound("proxy", CoreResolvedType.NORMAL, storm),
            outbound("target", CoreResolvedType.NORMAL, cotten),
        )))
        assertEquals(DnsDependency.Conflicting, DnsDependency.of(listOf(
            outbound("proxy", CoreResolvedType.NORMAL, storm),
            outbound("target", CoreResolvedType.NORMAL, soar),
        )))
    }

    @Test
    fun `a chain may hold one dns hop beside other profiles`() {
        assertEquals(
            DnsDependency.Single(DnsCore.of(storm)),
            DnsDependency.of(listOf(outbound("proxy", CoreResolvedType.PROXYCHAIN, vless, storm))),
        )
        assertEquals(
            DnsDependency.TwoDnsHops("proxy"),
            DnsDependency.of(listOf(outbound("proxy", CoreResolvedType.PROXYCHAIN, storm, cotten))),
        )
        // The same profile twice in a chain still needs two hops through the engine.
        assertEquals(
            DnsDependency.TwoDnsHops("proxy"),
            DnsDependency.of(listOf(outbound("proxy", CoreResolvedType.PROXYCHAIN, storm, stormAgain))),
        )
    }

    @Test
    fun `an incomplete dns profile is reported before the core is built`() {
        val missingKey = ProfileItem.create(EConfigType.STORMDNS).apply {
            remarks = "broken"
            server = "example.com"
            dnsOptions = DnsProfileOptions(domains = "example.com", encryptionKey = "").toJson()
        }
        val dependency = DnsDependency.of(listOf(outbound("proxy", CoreResolvedType.NORMAL, missingKey)))
        assertTrue(dependency is DnsDependency.Invalid)
        dependency as DnsDependency.Invalid
        assertEquals("broken", dependency.profile)
        assertEquals(DnsField.ENCRYPTION_KEY, dependency.problem.field)
        assertEquals(DnsProblemKind.KEY_REQUIRED, dependency.problem.kind)
    }
}

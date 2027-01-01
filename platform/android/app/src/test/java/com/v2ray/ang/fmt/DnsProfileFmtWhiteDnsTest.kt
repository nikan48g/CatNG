package com.v2ray.ang.fmt

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.v2ray.ang.core.ResolverListStore
import com.v2ray.ang.dto.CottenMaxOptions
import com.v2ray.ang.dto.CottenOptions
import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.enums.EConfigType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Base64

class DnsProfileFmtWhiteDnsTest {
    private val publicKey = Base64.getEncoder().encodeToString(ByteArray(32) { 7 })

    private fun link(scheme: String, root: JsonObject): String {
        val bytes = root.toString().toByteArray(Charsets.UTF_8)
        return "$scheme://" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun root(profile: JsonObject): JsonObject = JsonObject().apply {
        addProperty("schema", "whitedns.profile")
        addProperty("version", 1)
        add("profile", profile)
    }

    private fun stormProfile(
        name: String = "My Storm",
        domain: String = "tunnel.example.com",
        key: String = "secret-key",
        method: Int = 3,
    ) = JsonObject().apply {
        addProperty("name", name)
        add("server", JsonObject().apply {
            addProperty("domain", domain)
            addProperty("encryption_key", key)
            addProperty("encryption_method", method)
        })
    }

    @Test
    fun `official stormdns link maps profile and selects default resolver list`() {
        val config = DnsProfileFmt.parse(link("stormdns", root(stormProfile())))

        assertNotNull(config)
        assertEquals(EConfigType.STORMDNS, config!!.configType)
        assertEquals("My Storm", config.remarks)
        assertEquals("tunnel.example.com", config.server)
        val options = DnsProfileOptions.fromJson(config.dnsOptions)
        assertEquals("tunnel.example.com", options.domains)
        assertEquals("secret-key", options.encryptionKey)
        assertEquals(3, options.encryptionMethod)
        assertEquals(ResolverListStore.DEFAULT_ID, options.resolverListId)
        assertEquals("", options.resolvers)
    }

    @Test
    fun `official masterdns link creates MasterDNS profile`() {
        val config = DnsProfileFmt.parse(link("masterdns", root(stormProfile(name = "Master one"))))

        assertNotNull(config)
        assertEquals(EConfigType.MASTERDNS, config!!.configType)
        assertEquals("Master one", config.remarks)
    }

    @Test
    fun `official cottendns link maps Cotten and CottenMax settings`() {
        val max = JsonObject().apply {
            addProperty("holdMs", 700)
            addProperty("fecDownloadEnabled", true)
            addProperty("fecDataShards", 6)
            addProperty("fecParityShards", 2)
            addProperty("failoverAfterMs", 4000)
            addProperty("safeQName", 120)
            addProperty("maxQName", 250)
            addProperty("maxAnswer", 1200)
            addProperty("maxPathWindow", 64)
            addProperty("maxInflight", 128)
            addProperty("qnameLossGuard", true)
            addProperty("sessionIdleMs", 60000)
            addProperty("standbyDomains", "backup.example.com")
            addProperty("discoveryEnabled", true)
            addProperty("discoveryCountry", "ir")
            addProperty("discoveryCandidates", "9.9.9.9")
            addProperty("discoveryWant", 12)
            addProperty("discoveryConcurrency", 8)
            addProperty("discoveryPaceMs", 50)
            addProperty("discoverySampleRanges", 2)
            addProperty("discoveryNetworkId", "net")
            addProperty("discoveryCacheEnabled", true)
            addProperty("dnsPaddingBlockSize", 128)
            addProperty("labelCountJitter", true)
            addProperty("doh3FallbackToDoh", true)
        }
        val cotten = JsonObject().apply {
            addProperty("tunnelMode", "cottenmax")
            addProperty("configPreset", "survival")
            addProperty("transportMode", "doh")
            addProperty("deliveryMode", "txt-https")
            addProperty("qnameMode", "aggressive")
            addProperty("ipMode", "ipv4")
            addProperty("queryRateLimit", "off")
            addProperty("queryRateScope", "resolver")
            addProperty("timingMask", "light")
            addProperty("backgroundScanParallelism", 4)
            addProperty("resolverTlsServerName", "dns.example.com")
            addProperty("resolverTlsPin", "pin")
            addProperty("resolverDoTPort", "8853")
            addProperty("resolverDoHPort", "8443")
            addProperty("resolverDohPath", "/custom-query")
            add("cottenMaxOptions", max)
        }
        val profile = stormProfile(name = "Cotton", domain = "cot.example.com").apply {
            add("cottenSettings", cotten)
        }

        val config = DnsProfileFmt.parse(link("cottendns", root(profile)))

        assertNotNull(config)
        assertEquals(EConfigType.COTTENDNS, config!!.configType)
        val options = DnsProfileOptions.fromJson(config.dnsOptions)
        val c = options.cotten
        assertEquals("cottenmax", c.tunnelMode)
        assertEquals("survival", c.configPreset)
        assertEquals("doh", c.transport)
        assertEquals("TXT,HTTPS", c.queryTypes)
        assertEquals(32, c.qnameLabelLength)
        assertEquals("ipv4", c.ipMode)
        assertEquals(0, c.queryRateLimit)
        assertEquals("resolver", c.queryRateScope)
        assertEquals(0.3, c.timingJitter)
        assertEquals(4, c.backgroundScanParallelism)
        assertEquals("dns.example.com", c.resolverTlsServerName)
        assertEquals("pin", c.resolverTlsPin)
        assertEquals(8853, c.resolverDotPort)
        assertEquals(8443, c.resolverDohPort)
        assertEquals("/custom-query", c.resolverDohPath)
        assertEquals(700, c.max.holdMs)
        assertTrue(c.max.fecDownloadEnabled)
        assertEquals(6, c.max.fecDataShards)
        assertEquals(2, c.max.fecParityShards)
        assertEquals(4000, c.max.failoverAfterMs)
        assertEquals(120, c.max.safeQName)
        assertEquals(250, c.max.maxQName)
        assertEquals(1200, c.max.maxAnswer)
        assertEquals(64, c.max.maxPathWindow)
        assertEquals(128, c.max.maxInflight)
        assertTrue(c.max.qnameLossGuard)
        assertEquals(60000, c.max.sessionIdleMs)
        assertEquals("backup.example.com", c.max.standbyDomains)
        assertTrue(c.max.discoveryEnabled)
        assertEquals("ir", c.max.discoveryCountry)
        assertEquals("9.9.9.9", c.max.discoveryCandidates)
        assertEquals(12, c.max.discoveryWant)
        assertEquals(8, c.max.discoveryConcurrency)
        assertEquals(50, c.max.discoveryPaceMs)
        assertEquals(2, c.max.discoverySampleRanges)
        assertEquals("net", c.max.discoveryNetworkId)
        assertTrue(c.max.discoveryCacheEnabled)
        assertEquals(128, c.max.dnsPaddingBlockSize)
        assertTrue(c.max.labelCountJitter)
        assertTrue(c.max.http3Fallback)
    }

    @Test
    fun `official cottendns compatibility preset forces legacy compatible fields`() {
        val cotten = JsonObject().apply {
            addProperty("configPreset", "master-storm")
            addProperty("tunnelMode", "cottenmax")
            addProperty("transportMode", "doh")
            addProperty("queryRateLimit", "5")
        }
        val profile = stormProfile(name = "Compat").apply { add("cottenSettings", cotten) }

        val config = DnsProfileFmt.parse(link("cottendns", root(profile)))

        assertNotNull(config)
        val c = DnsProfileOptions.fromJson(config!!.dnsOptions).cotten
        assertEquals("default", c.configPreset)
        assertEquals("legacy", c.tunnelMode)
        assertEquals("udp", c.transport)
        assertEquals("TXT", c.queryTypes)
        assertEquals(63, c.qnameLabelLength)
        assertEquals(5, c.queryRateLimit)
    }

    @Test
    fun `official soar link maps settings and explicit resolvers`() {
        val profile = JsonObject().apply {
            addProperty("name", "Soar one")
            add("server", JsonObject().apply {
                addProperty("domain", "zone.example.com")
                addProperty("public_key", publicKey)
            })
            add("resolvers", JsonArray().apply {
                add("8.8.8.8")
                add("1.1.1.1:53")
            })
            add("soarSettings", JsonObject().apply {
                addProperty("transport", "on")
                addProperty("discovery", false)
                addProperty("country", "DE")
                addProperty("maxInflight", 64)
                addProperty("maxStreams", 64)
                addProperty("maxPathWindow", 16)
                addProperty("sessionIdleSeconds", 60)
            })
        }

        val config = DnsProfileFmt.parse(link("soar", root(profile)))

        assertNotNull(config)
        assertEquals(EConfigType.SOAR, config!!.configType)
        assertEquals("Soar one", config.remarks)
        val options = DnsProfileOptions.fromJson(config.dnsOptions)
        assertEquals("zone.example.com", options.domains)
        assertEquals(publicKey, options.encryptionKey)
        assertEquals("on", options.soar.transport)
        assertFalse(options.soar.discovery)
        assertEquals("DE", options.soar.country)
        assertEquals(64, options.soar.maxInflight)
        assertEquals(64, options.soar.maxStreams)
        assertEquals(16, options.soar.maxPathWindow)
        assertEquals(60, options.soar.sessionIdleSeconds)
        assertEquals(listOf("8.8.8.8", "1.1.1.1:53"), options.soar.resolvers.lines())
    }

    @Test
    fun `official soar link without resolvers falls back to 1_1_1_1`() {
        val profile = JsonObject().apply {
            addProperty("name", "Soar defaults")
            add("server", JsonObject().apply {
                addProperty("domain", "zone.example.com")
                addProperty("public_key", publicKey)
            })
        }

        val config = DnsProfileFmt.parse(link("soar", root(profile)))

        assertNotNull(config)
        val options = DnsProfileOptions.fromJson(config!!.dnsOptions)
        assertEquals("1.1.1.1", options.soar.resolvers)
    }

    @Test
    fun `official link validates schema version and required fields`() {
        val badSchema = root(stormProfile()).apply { addProperty("schema", "other.profile") }
        assertNull(DnsProfileFmt.parse(link("stormdns", badSchema)))

        val badVersion = root(stormProfile()).apply { addProperty("version", 2) }
        assertNull(DnsProfileFmt.parse(link("stormdns", badVersion)))

        val noDomain = root(stormProfile(domain = ""))
        assertNull(DnsProfileFmt.parse(link("stormdns", noDomain)))

        val noKey = root(stormProfile(key = ""))
        assertNull(DnsProfileFmt.parse(link("stormdns", noKey)))
    }

    @Test
    fun `resolver list id resolves live entries while inline resolvers remain the fallback`() {
        ResolverListStore.setListsForTests(
            builtIn = listOf("9.9.9.9", "1.1.1.1"),
            custom = emptyList(),
        )
        val defaultOptions = DnsProfileOptions(
            domains = "example.com",
            encryptionKey = "k",
            resolverListId = ResolverListStore.DEFAULT_ID,
        )
        val resolved = defaultOptions.withResolvedResolverList()
        assertEquals("9.9.9.9\n1.1.1.1", resolved.resolvers)
        assertEquals("9.9.9.9\n1.1.1.1", resolved.soar.resolvers)

        val inline = DnsProfileOptions(
            domains = "example.com",
            encryptionKey = "k",
            resolvers = "8.8.8.8",
        )
        assertEquals("8.8.8.8", inline.withResolvedResolverList().resolvers)

        val missing = inline.copy(resolverListId = "resolver-missing")
        assertEquals("8.8.8.8", missing.withResolvedResolverList().resolvers)

        val custom = defaultOptions.copy(cotten = CottenOptions(max = CottenMaxOptions()))
        assertEquals("9.9.9.9\n1.1.1.1", custom.withResolvedResolverList().resolvers)
    }
}

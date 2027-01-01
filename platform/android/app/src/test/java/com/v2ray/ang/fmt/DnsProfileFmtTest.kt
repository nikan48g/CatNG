package com.v2ray.ang.fmt

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.CottenMaxOptions
import com.v2ray.ang.dto.CottenOptions
import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.dto.SoarOptions
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.DnsEngine
import com.v2ray.ang.enums.EConfigType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Base64

class DnsProfileFmtTest {

    private val pubkey = Base64.getEncoder().encodeToString(ByteArray(32) { 9 })

    private fun link(config: ProfileItem) = config.configType.protocolScheme + DnsProfileFmt.toUri(config)

    private fun profile(type: EConfigType, options: DnsProfileOptions, remarks: String = "My DNS") =
        ProfileItem.create(type).apply {
            this.remarks = remarks
            dnsOptions = options.normalized().toJson()
            server = DnsProfileOptions.normalizeDomains(options.domains).firstOrNull()
        }

    @Test
    fun `storm and master links round trip`() {
        listOf(EConfigType.MASTERDNS, EConfigType.STORMDNS).forEach { type ->
            val original = profile(
                type,
                DnsProfileOptions(
                    domains = "example.com, b.example.com",
                    encryptionKey = "secret key+/=",
                    encryptionMethod = 4,
                    resolvers = "8.8.8.8\n[2001:4860:4860::8888]:53",
                ),
                remarks = "Storm DNS",
            )
            val uri = link(original)
            assertTrue(uri.startsWith(type.protocolScheme), uri)
            val parsed = DnsProfileFmt.parse(uri)
            assertNotNull(parsed)
            assertEquals(type, parsed!!.configType)
            assertEquals("Storm DNS", parsed.remarks)
            assertEquals("example.com", parsed.server)
            val expected = DnsProfileOptions.fromJson(original.dnsOptions)
            assertEquals(expected, DnsProfileOptions.fromJson(parsed.dnsOptions))
            assertEquals("secret key+/=", DnsProfileOptions.fromJson(parsed.dnsOptions).encryptionKey)
            assertEquals("8.8.8.8\n[2001:4860:4860::8888]:53", DnsProfileOptions.fromJson(parsed.dnsOptions).resolvers)
        }
    }

    @Test
    fun `cottendns link keeps advanced settings`() {
        val options = DnsProfileOptions(
            domains = "example.com",
            encryptionKey = "key-1",
            encryptionMethod = 2,
            cotten = CottenOptions(
                configPreset = "survival",
                tunnelMode = "cottenmax",
                transport = "dot",
                ipMode = "dual",
                queryTypes = "TXT,HTTPS",
                qnameLabelLength = 42,
                rateLimitEnabled = false,
                timingJitter = 0.35,
                backgroundScanParallelism = 3,
                resolverTlsServerName = "dns.example.com",
                resolverTlsPin = "pin",
                resolverDotPort = 8853,
                resolverDohPort = 8443,
                resolverDohPath = "/q",
                max = CottenMaxOptions(
                    holdMs = 800,
                    fecDownloadEnabled = true,
                    fecDataShards = 6,
                    fecParityShards = 2,
                    failoverAfterMs = 2000,
                    safeQName = 110,
                    maxQName = 220,
                    maxAnswer = 900,
                    maxPathWindow = 128,
                    maxInflight = 300,
                    qnameLossGuard = true,
                    sessionIdleMs = 45000,
                    standbyDomains = "backup.example.com",
                    discoveryEnabled = true,
                    discoveryCountry = "ir",
                    discoveryCandidates = "9.9.9.9",
                    discoveryWant = 6,
                    discoveryConcurrency = 4,
                    discoveryPaceMs = 250,
                    discoverySampleRanges = 32,
                    discoveryNetworkId = "net",
                    discoveryCacheEnabled = true,
                    dnsPaddingBlockSize = 128,
                    labelCountJitter = true,
                    http3Fallback = true,
                ),
            ),
        )
        val original = profile(EConfigType.COTTENDNS, options, remarks = "کت‌دی‌ان‌اس")
        val uri = link(original)
        val parsed = DnsProfileFmt.parse(uri)
        assertNotNull(parsed, uri)
        assertEquals(EConfigType.COTTENDNS, parsed!!.configType)
        assertEquals("کت‌دی‌ان‌اس", parsed.remarks)
        assertEquals(options.normalized(), DnsProfileOptions.fromJson(parsed.dnsOptions))
    }

    @Test
    fun `soar link round trips settings and key`() {
        val options = DnsProfileOptions(
            domains = "t.example.com",
            encryptionKey = pubkey,
            soar = SoarOptions(
                transport = "on",
                discovery = false,
                country = "",
                discoveryWant = 8,
                discoveryConcurrency = 4,
                discoveryPaceMs = 500,
                discoveryCandidates = "9.9.9.9",
                discoverySampleRanges = 16,
                discoveryCache = false,
                resolvers = "8.8.8.8\n1.1.1.1:5353",
                safeQName = 120,
                maxQName = 200,
                maxAnswer = 1000,
                holdMs = 600,
                maxInflight = 64,
                maxPathWindow = 16,
                maxStreams = 40,
                streamWindowKiB = 128,
                sendBufferKiB = 48,
                sessionIdleSeconds = 60,
                dialTimeoutSeconds = 30,
            ),
        )
        val original = profile(EConfigType.SOAR, options, remarks = "Soar 🚀")
        val uri = link(original)
        assertTrue(uri.startsWith(AppConfig.SOAR), uri)
        val parsed = DnsProfileFmt.parse(uri)
        assertNotNull(parsed, uri)
        assertEquals(EConfigType.SOAR, parsed!!.configType)
        assertEquals("Soar 🚀", parsed.remarks)
        assertEquals(pubkey, DnsProfileOptions.fromJson(parsed.dnsOptions).encryptionKey)
        assertEquals(options.normalized(), DnsProfileOptions.fromJson(parsed.dnsOptions))
    }

    @Test
    fun `whitedns soar share link imports profile fields and settings`() {
        val link = "soar://eyJwcm9maWxlIjp7ImlkIjoiZGM4MGYyMzNiZjQyNDg0MzdjZDMyZWU0N2NlOWRkYTgiLCJuYW1lIjoid2hpdGVkbnMgcHVibGljIDIiLCJyZXNvbHZlcnMiOlsiMS4xLjEuMSIsIjguOC44LjgiXSwic2VydmVyIjp7ImRvbWFpbiI6IjNzYXBlbTU3aWplZWc3Z3RmM3NoejIuc29hci53aGl0ZWRucy5kb3dubG9hZCIsInB1YmxpY19rZXkiOiJ1VVdrOU4yc3lXVG1sUUFPOHlsa3ZpaWkxSVFHRjlJa0JabFFSYkZsNjNNPSJ9LCJzb2FyU2V0dGluZ3MiOnsidHJhbnNwb3J0IjoiYXV0byIsImRpc2NvdmVyeSI6dHJ1ZSwiZGlzY292ZXJ5V2FudCI6MiwiZGlzY292ZXJ5Q29uY3VycmVuY3kiOjIsImRpc2NvdmVyeVBhY2VNcyI6MTAwMCwic2FmZVFOYW1lIjoxMDEsIm1heFFOYW1lIjoyNTMsIm1heEFuc3dlciI6MTIzMiwiaG9sZE1zIjo1MDAsIm1heEluZmxpZ2h0IjoxMjgsIm1heFBhdGhXaW5kb3ciOjMyLCJtYXhTdHJlYW1zIjoxMjgsInN0cmVhbVdpbmRvd0tpQiI6MjU2LCJzZW5kQnVmZmVyS2lCIjo2NCwic2Vzc2lvbklkbGVTZWNvbmRzIjo5MCwiZGlhbFRpbWVvdXRTZWNvbmRzIjo5MCwiY291bnRyeSI6IklSIn19LCJzY2hlbWEiOiJ3aGl0ZWRucy5wcm9maWxlIiwidmVyc2lvbiI6MX0"

        val parsed = DnsProfileFmt.parse(link)

        assertNotNull(parsed)
        assertEquals(EConfigType.SOAR, parsed!!.configType)
        assertEquals("whitedns public 2", parsed.remarks)
        assertEquals("3sapem57ijeeg7gtf3shz2.soar.whitedns.download", parsed.server)
        val options = DnsProfileOptions.fromJson(parsed.dnsOptions)
        assertEquals("3sapem57ijeeg7gtf3shz2.soar.whitedns.download", options.domains)
        assertEquals("uUWk9N2syWTmlQAO8ylkviii1IQGF9IkBZlQRbFl63M=", options.encryptionKey)
        val expected = SoarOptions(
            transport = "auto",
            discovery = true,
            country = "IR",
            discoveryWant = 2,
            discoveryConcurrency = 2,
            discoveryPaceMs = 1000,
            resolvers = "1.1.1.1\n8.8.8.8",
            safeQName = 101,
            maxQName = 253,
            maxAnswer = 1232,
            holdMs = 500,
            maxInflight = 128,
            maxPathWindow = 32,
            maxStreams = 128,
            streamWindowKiB = 256,
            sendBufferKiB = 64,
            sessionIdleSeconds = 90,
            dialTimeoutSeconds = 90,
        )
        assertEquals(expected, options.soar)
        assertEquals(expected, DnsProfileOptions.fromJson(parsed.dnsOptions, normalize = false).soar)
    }

    @Test
    fun `invalid whitedns share links are rejected`() {
        fun encoded(json: String) = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(json.toByteArray(Charsets.UTF_8))

        assertNull(DnsProfileFmt.parse("soar://not-base64!"))
        assertNull(DnsProfileFmt.parse("soar://" + encoded("""{"profile":{"server":{"domain":"t.example.com","public_key":"$pubkey"}}}""")))
        assertNull(DnsProfileFmt.parse("soar://" + encoded("""{"schema":"other","version":1,"profile":{"server":{"domain":"t.example.com","public_key":"$pubkey"}}}""")))
        assertNull(DnsProfileFmt.parse("soar://" + encoded("""{"schema":"whitedns.profile","version":1,"profile":{"server":{"domain":"bad","public_key":"$pubkey"}}}""")))
        assertNull(DnsProfileFmt.parse("soar://" + encoded("""{"schema":"whitedns.profile","version":1,"profile":{"server":{"domain":"t.example.com","public_key":"invalid"}}}""")))
    }

    @Test
    fun `whitedns share link with padded base64 decodes too`() {
        val json = """{"schema":"whitedns.profile","version":1,"profile":{"name":"Padded","resolvers":["9.9.9.9"],"server":{"domain":"t.example.com","public_key":"$pubkey"},"soarSettings":{"discovery":false}}}"""
        val payload = Base64.getUrlEncoder().encodeToString(json.toByteArray(Charsets.UTF_8))
        val parsed = DnsProfileFmt.parse("soar://$payload")
        assertNotNull(parsed)
        assertEquals("Padded", parsed!!.remarks)
        val options = DnsProfileOptions.fromJson(parsed.dnsOptions)
        assertEquals("t.example.com", parsed.server)
        assertEquals("9.9.9.9", options.soar.resolvers)
        assertTrue(!options.soar.discovery)
    }

    @Test
    fun `invalid links are rejected`() {
        assertNull(DnsProfileFmt.parse("stormdns://example.com?method=1#NoKey"))
        assertNull(DnsProfileFmt.parse("stormdns://?key=abc&method=1#NoDomain"))
        assertNull(DnsProfileFmt.parse("stormdns://example.com?key=abc&method=9#BadMethod"))
        assertNull(DnsProfileFmt.parse("unknown://example.com?key=abc#x"))
        assertNull(DnsProfileFmt.parse("soar://localhost?pubkey=$pubkey#badzone"))
        assertNull(DnsProfileFmt.parse("soar://t.example.com?pubkey=invalid#badkey"))
        assertNull(DnsProfileFmt.parse("not a link"))
    }

    @Test
    fun `link without fragment names the profile after its domain`() {
        val parsed = DnsProfileFmt.parse("masterdns://example.com?key=secret&method=1")
        assertNotNull(parsed)
        assertEquals("example.com", parsed!!.remarks)
        assertEquals("example.com", parsed.server)
    }

    @Test
    fun `scheme constants of the four engines match their config types`() {
        assertEquals(AppConfig.MASTERDNS, EConfigType.MASTERDNS.protocolScheme)
        assertEquals(AppConfig.STORMDNS, EConfigType.STORMDNS.protocolScheme)
        assertEquals(AppConfig.COTTENDNS, EConfigType.COTTENDNS.protocolScheme)
        assertEquals(AppConfig.SOAR, EConfigType.SOAR.protocolScheme)
        DnsEngine.entries.forEach { assertEquals(it, DnsEngine.fromScheme(it.protocolScheme.trimEnd(':'))) }
    }
}

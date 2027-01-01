package com.v2ray.ang.dto

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DnsProfileOptionsTest {

    @Test
    fun `empty text keeps defaults`() {
        val options = DnsProfileOptions.fromJson(null)
        assertEquals(1, options.encryptionMethod)
        assertEquals("legacy", options.cotten.tunnelMode)
        assertEquals("default", options.cotten.configPreset)
        assertEquals(101, options.soar.safeQName)
        assertEquals(253, options.soar.maxQName)
        assertTrue(options.soar.discovery)
        assertEquals("IR", options.soar.country)
    }

    @Test
    fun `malformed json falls back to defaults`() {
        assertEquals(DnsProfileOptions(), DnsProfileOptions.fromJson("{not json"))
        assertEquals(DnsProfileOptions(), DnsProfileOptions.fromJson("[1,2]"))
    }

    @Test
    fun `partial json fills missing fields with defaults`() {
        val options = DnsProfileOptions.fromJson(
            """{"domains":"Example.COM., b.example.com","encryptionKey":" secret ","cotten":{"tunnelMode":"cottenmax","max":{"holdMs":900}}}""",
            normalize = false,
        )
        assertEquals("Example.COM., b.example.com", options.domains)
        assertEquals("cottenmax", options.cotten.tunnelMode)
        assertEquals(900, options.cotten.max.holdMs)
        assertEquals(253, options.cotten.max.maxQName)
        assertEquals("IR", options.soar.country)
        assertEquals(1, options.encryptionMethod)
    }

    @Test
    fun `json round trip keeps every field`() {
        val original = DnsProfileOptions(
            domains = "a.example.com, b.example.com",
            encryptionKey = "k-123",
            encryptionMethod = 5,
            resolvers = "8.8.8.8\n1.1.1.1:5353",
            cotten = CottenOptions(
                configPreset = "survival",
                tunnelMode = "cottenmax",
                transport = "doh",
                ipMode = "ipv4",
                queryTypes = "TXT,HTTPS",
                qnameLabelLength = 42,
                rateLimitEnabled = false,
                queryRateLimit = 8,
                queryRateScope = "resolver",
                queryRateBurst = 3,
                timingJitter = 0.15,
                backgroundScanParallelism = 4,
                resolverTlsServerName = "dns.example.com",
                resolverTlsPin = "pin",
                resolverDotPort = 853,
                resolverDohPort = 8443,
                resolverDohPath = "/custom",
                max = CottenMaxOptions(
                    holdMs = 700,
                    fecDownloadEnabled = true,
                    fecDataShards = 8,
                    fecParityShards = 2,
                    failoverAfterMs = 4500,
                    safeQName = 120,
                    maxQName = 200,
                    maxAnswer = 1000,
                    maxPathWindow = 64,
                    maxInflight = 512,
                    qnameLossGuard = true,
                    sessionIdleMs = 60000,
                    standbyDomains = "c.example.com",
                    discoveryEnabled = true,
                    discoveryCountry = "IR",
                    discoveryCandidates = "9.9.9.9",
                    discoveryWant = 8,
                    discoveryConcurrency = 4,
                    discoveryPaceMs = 500,
                    discoverySampleRanges = 64,
                    discoveryNetworkId = "net1",
                    discoveryCacheEnabled = true,
                    dnsPaddingBlockSize = 128,
                    labelCountJitter = true,
                    http3Fallback = true,
                ),
            ),
            soar = SoarOptions(transport = "only", discovery = false, country = "", discoveryWant = 5),
        ).normalized()
        val restored = DnsProfileOptions.fromJson(original.toJson())
        assertEquals(original, restored)
    }

    @Test
    fun `normalization cleans domains keys and out of range numbers`() {
        val options = DnsProfileOptions(
            domains = " Example.COM.,\n b.example.com ; example.com ",
            encryptionKey = "  secret  ",
            encryptionMethod = 99,
            resolvers = " 8.8.8.8 ,, 1.1.1.1 ",
            cotten = CottenOptions(
                configPreset = "unknown",
                tunnelMode = "weird",
                transport = "ftp",
                ipMode = "nope",
                queryTypes = "txt, junk, https",
                qnameLabelLength = 2,
                queryRateLimit = -5,
                queryRateBurst = 0,
                timingJitter = 2.0,
                backgroundScanParallelism = 999,
                resolverDohPath = "dns-query",
                max = CottenMaxOptions(
                    holdMs = 555,
                    safeQName = 200,
                    maxQName = 100,
                    maxAnswer = 9999,
                    standbyDomains = "C.Example.COM.",
                    discoveryCountry = "ir",
                    discoveryCandidates = "9.9.9.9",
                ),
            ),
            soar = SoarOptions(
                transport = "udp",
                country = "iran",
                discoveryWant = 0,
                maxQName = 10,
                sessionIdleSeconds = 500,
            ),
        ).normalized()
        assertEquals("example.com, b.example.com", options.domains)
        assertEquals("secret", options.encryptionKey)
        assertEquals(5, options.encryptionMethod)
        assertEquals("8.8.8.8\n1.1.1.1", options.resolvers)
        assertEquals("default", options.cotten.configPreset)
        assertEquals("legacy", options.cotten.tunnelMode)
        assertEquals("preset", options.cotten.transport)
        assertEquals("auto", options.cotten.ipMode)
        assertEquals("TXT,HTTPS", options.cotten.queryTypes)
        assertEquals(0, options.cotten.qnameLabelLength)
        assertEquals(0, options.cotten.queryRateLimit)
        assertEquals(1, options.cotten.queryRateBurst)
        assertEquals(1.0, options.cotten.timingJitter)
        assertEquals(100, options.cotten.backgroundScanParallelism)
        assertEquals("/dns-query", options.cotten.resolverDohPath)
        assertEquals(500, options.cotten.max.holdMs)
        assertEquals(200, options.cotten.max.safeQName)
        assertEquals(200, options.cotten.max.maxQName)
        assertEquals(1232, options.cotten.max.maxAnswer)
        assertEquals("c.example.com", options.cotten.max.standbyDomains)
        assertEquals("ir", options.cotten.max.discoveryCountry)
        assertEquals("9.9.9.9", options.cotten.max.discoveryCandidates)
        assertEquals("auto", options.soar.transport)
        assertEquals("", options.soar.country)
        assertEquals(1, options.soar.discoveryWant)
        assertEquals(101, options.soar.maxQName)
        assertEquals(110, options.soar.sessionIdleSeconds)
        assertFalse(options.cotten.max.dnsPaddingBlockSize != 0)
    }
}

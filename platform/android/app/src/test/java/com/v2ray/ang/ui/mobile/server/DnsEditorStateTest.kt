package com.v2ray.ang.ui.mobile.server

import com.v2ray.ang.core.DnsField
import com.v2ray.ang.core.DnsProblemKind
import com.v2ray.ang.core.DnsProfileValidator
import com.v2ray.ang.core.DnsValidationProblem
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.DnsEngine
import com.v2ray.ang.enums.EConfigType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DnsEditorStateTest {

    @Test
    fun `cotten form maps to validated options and back`() {
        var state = DnsEditorState(
            remarks = "My Cotten",
            domains = "Example.com, b.example.com",
            encryptionKey = " secret ",
            encryptionMethod = 2,
            resolvers = "8.8.8.8\n1.1.1.1",
            configPreset = "survival",
            tunnelMode = "cottenmax",
            transport = "doh",
            ipMode = "ipv4",
            queryTypes = "TXT,HTTPS",
            qnameLabelLength = "42",
            rateLimitEnabled = false,
            queryRateLimit = "0",
            queryRateScope = "domain",
            queryRateBurst = "2",
            timingMask = "strong",
            backgroundScanParallelism = "3",
            resolverTlsServerName = "dns.example.com",
            resolverTlsPin = "pin",
            resolverDotPort = "8853",
            resolverDohPort = "8443",
            resolverDohPath = "/q",
            holdMs = "700",
            fecDownloadEnabled = true,
            fecDataShards = "6",
            fecParityShards = "2",
            failoverAfterMs = "4000",
            safeQName = "120",
            maxQName = "200",
            maxAnswer = "1000",
            maxPathWindow = "64",
            maxInflight = "512",
            qnameLossGuard = true,
            sessionIdleMs = "60000",
            standbyDomains = "backup.example.com",
            discoveryEnabled = true,
            discoveryCountry = "ir",
            discoveryCandidates = "9.9.9.9",
            discoveryWant = "8",
            discoveryConcurrency = "4",
            discoveryPaceMs = "500",
            discoverySampleRanges = "64",
            discoveryNetworkId = "net",
            discoveryCacheEnabled = true,
            dnsPaddingBlockSize = "128",
            labelCountJitter = true,
            http3Fallback = true,
        )
        val problems = mutableListOf<DnsValidationProblem>()
        val options = state.toOptions(DnsEngine.COTTEN, problems)
        assertTrue(problems.isEmpty(), problems.toString())
        assertTrue(DnsProfileValidator.validate(DnsEngine.COTTEN, state.remarks, options).isEmpty())
        val profile = state.toProfile(ProfileItem.create(EConfigType.COTTENDNS), DnsEngine.COTTEN, options)
        assertEquals("My Cotten", profile.remarks)
        assertEquals("example.com", profile.server)
        val restored = DnsEditorState.fromProfile(profile)
        assertEquals(state.copy(domains = "example.com, b.example.com", encryptionKey = "secret").copy(rateLimitEnabled = false), restored.copy())
        assertEquals(0.35, options.cotten.timingJitter)
        assertEquals(120, options.cotten.max.safeQName)
    }

    @Test
    fun `hidden cottenmax fields do not block a legacy save`() {
        val state = DnsEditorState(
            remarks = "Legacy",
            domains = "example.com",
            encryptionKey = "key",
            tunnelMode = "legacy",
            transport = "auto",
            holdMs = "not a number",
            resolverDotPort = "bad",
        )
        val problems = mutableListOf<DnsValidationProblem>()
        val options = state.toOptions(DnsEngine.COTTEN, problems)
        assertTrue(problems.isEmpty(), problems.toString())
        assertTrue(DnsProfileValidator.validate(DnsEngine.COTTEN, "Legacy", options).isEmpty())
        assertEquals(500, options.cotten.max.holdMs)
        assertEquals(853, options.cotten.resolverDotPort)
    }

    @Test
    fun `soar form maps every tunable`() {
        val key = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="
        val state = DnsEditorState(
            remarks = "Soar",
            domains = "t.example.com",
            encryptionKey = key,
            soarTransport = "only",
            soarDiscovery = true,
            soarCountry = "US",
            soarDiscoveryWant = "4",
            soarDiscoveryConcurrency = "3",
            soarDiscoveryPaceMs = "700",
            soarDiscoveryCandidates = "9.9.9.9",
            soarDiscoverySampleRanges = "12",
            soarDiscoveryCache = false,
            soarResolvers = "8.8.8.8\n1.1.1.1:5353",
            soarSafeQName = "120",
            soarMaxQName = "200",
            soarMaxAnswer = "1000",
            soarHoldMs = "600",
            soarMaxInflight = "64",
            soarMaxPathWindow = "16",
            soarMaxStreams = "32",
            soarStreamWindowKiB = "128",
            soarSendBufferKiB = "48",
            soarSessionIdleSeconds = "60",
            soarDialTimeoutSeconds = "30",
        )
        val problems = mutableListOf<DnsValidationProblem>()
        val options = state.toOptions(DnsEngine.SOAR, problems)
        assertTrue(problems.isEmpty(), problems.toString())
        assertTrue(DnsProfileValidator.validate(DnsEngine.SOAR, "Soar", options).isEmpty())
        assertEquals("only", options.soar.transport)
        assertEquals("US", options.soar.normalized().country)
        assertEquals("8.8.8.8\n1.1.1.1:5353", options.soar.resolvers)
        assertEquals(64, options.soar.maxInflight)
        assertEquals(30, options.soar.dialTimeoutSeconds)
        val profile = state.toProfile(ProfileItem.create(EConfigType.SOAR), DnsEngine.SOAR, options)
        assertEquals("t.example.com", profile.server)
        val restored = DnsEditorState.fromProfile(profile)
        assertEquals("only", restored.soarTransport)
        assertEquals("64", restored.soarMaxInflight)
        assertEquals("30", restored.soarDialTimeoutSeconds)
    }

    @Test
    fun `non numeric fields are reported per field`() {
        val state = DnsEditorState(
            remarks = "Bad numbers",
            domains = "example.com",
            encryptionKey = "key",
            tunnelMode = "cottenmax",
            holdMs = "abc",
            safeQName = "xyz",
            queryRateLimit = "",
        )
        val problems = mutableListOf<DnsValidationProblem>()
        state.toOptions(DnsEngine.COTTEN, problems)
        assertEquals(
            listOf(
                DnsField.COTTEN_MAX_HOLD,
                DnsField.COTTEN_MAX_SAFE_QNAME,
                DnsField.COTTEN_RATE_LIMIT,
            ),
            problems.map { it.field },
        )
        assertTrue(problems.all { it.kind == DnsProblemKind.NUMBER_INVALID })
    }

    @Test
    fun `soar needs discovery or explicit resolvers`() {
        val key = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="
        val state = DnsEditorState(
            remarks = "Soar",
            domains = "t.example.com",
            encryptionKey = key,
            soarDiscovery = false,
            soarResolvers = "",
        )
        val problems = mutableListOf<DnsValidationProblem>()
        val options = state.toOptions(DnsEngine.SOAR, problems)
        val validation = DnsProfileValidator.validate(DnsEngine.SOAR, state.remarks, options)
        assertTrue(validation.any { it.field == DnsField.SOAR_RESOLVERS && it.kind == DnsProblemKind.DISCOVERY_OR_RESOLVER_REQUIRED })
    }
}

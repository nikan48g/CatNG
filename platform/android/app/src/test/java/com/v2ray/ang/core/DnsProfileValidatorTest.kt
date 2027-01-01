package com.v2ray.ang.core

import com.v2ray.ang.dto.CottenMaxOptions
import com.v2ray.ang.dto.CottenOptions
import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.dto.SoarOptions
import com.v2ray.ang.enums.DnsEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Base64

class DnsProfileValidatorTest {

    private val key = "dGVzdC1rZXktMTIz"

    private fun base(engine: DnsEngine) = DnsProfileOptions(
        domains = if (engine == DnsEngine.SOAR) "t.example.com" else "example.com",
        encryptionKey = if (engine == DnsEngine.SOAR) {
            Base64.getEncoder().encodeToString(ByteArray(32) { 7 })
        } else key,
    )

    private fun kinds(engine: DnsEngine, options: DnsProfileOptions, remarks: String = "Profile") =
        DnsProfileValidator.validate(engine, remarks, options).map { it.kind to it.field }

    @Test
    fun `minimal profiles of every engine are valid`() {
        DnsEngine.entries.forEach { engine ->
            assertTrue(DnsProfileValidator.validate(engine, "My profile", base(engine)).isEmpty(), "engine $engine")
        }
    }

    @Test
    fun `required fields of common engines are reported`() {
        val problems = DnsProfileValidator.validate(DnsEngine.STORM, " ", DnsProfileOptions())
        assertTrue(problems.any { it.field == DnsField.NAME && it.kind == DnsProblemKind.NAME_REQUIRED })
        assertTrue(problems.any { it.field == DnsField.DOMAINS && it.kind == DnsProblemKind.DOMAIN_REQUIRED })
        assertTrue(problems.any { it.field == DnsField.ENCRYPTION_KEY && it.kind == DnsProblemKind.KEY_REQUIRED })
    }

    @Test
    fun `invalid domains methods and resolvers are rejected`() {
        val options = base(DnsEngine.STORM).copy(
            domains = "bad domain!.com",
            encryptionMethod = 6,
            resolvers = "8.8.8.8, not-an-ip",
        )
        val problems = DnsProfileValidator.validate(DnsEngine.STORM, "p", options)
        assertTrue(problems.any { it.field == DnsField.DOMAINS && it.kind == DnsProblemKind.DOMAIN_INVALID })
        assertTrue(problems.any { it.field == DnsField.ENCRYPTION_METHOD && it.kind == DnsProblemKind.METHOD_INVALID })
        assertTrue(problems.any { it.field == DnsField.RESOLVERS && it.kind == DnsProblemKind.RESOLVER_INVALID && it.arg == "not-an-ip" })
    }

    @Test
    fun `resolver entries accept the documented formats`() {
        listOf(
            "8.8.8.8",
            "1.1.1.1:5353",
            "192.168.1.0/30",
            "192.168.1.0/30:5353",
            "[2001:4860:4860::8888]:53",
            "2606:4700:4700::1111",
            "[2606:4700:4700::1111]",
        ).forEach { assertTrue(DnsResolvers.isValid(it), it) }
        listOf(
            "",
            "dns.google",
            "999.1.1.1",
            "8.8.8.8:0",
            "8.8.8.8:70000",
            "192.168.1.0/8",
            "192.168.1.0/30:abc",
            "[2001:db8::1",
            "1.2.3.4:53:53",
        ).forEach { assertFalse(DnsResolvers.isValid(it), it) }
    }

    @Test
    fun `legacy cotten ignores cottenmax options and allows rate limits`() {
        val cotten = CottenOptions(
            tunnelMode = "legacy",
            queryRateLimit = 5,
            max = CottenMaxOptions(holdMs = 550, safeQName = 200, maxQName = 100, dnsPaddingBlockSize = 64),
        )
        val problems = DnsProfileValidator.validate(DnsEngine.COTTEN, "p", base(DnsEngine.COTTEN).copy(cotten = cotten))
        assertTrue(problems.isEmpty(), problems.toString())
    }

    @Test
    fun `cottenmax rejects rate limits bad hold domains padding and ranges`() {
        val cotten = CottenOptions(
            tunnelMode = "cottenmax",
            queryRateLimit = 5,
            transport = "auto",
            max = CottenMaxOptions(
                holdMs = 550,
                safeQName = 200,
                maxQName = 100,
                standbyDomains = "b.com, c.com, d.com, e.com, f.com, g.com, h.com, i.com",
                discoveryCountry = "irn",
                discoveryPaceMs = 0,
                discoveryWant = 0,
                discoveryConcurrency = 100,
                discoverySampleRanges = 99999,
                discoveryCandidates = "bad resolver",
                discoveryNetworkId = "x".repeat(257),
                dnsPaddingBlockSize = 10,
                fecDownloadEnabled = true,
                fecDataShards = 30,
                fecParityShards = 9,
                failoverAfterMs = 50,
                maxAnswer = 100,
                maxPathWindow = 0,
                maxInflight = 0,
                sessionIdleMs = 100,
            ),
        )
        val problems = DnsProfileValidator.validate(DnsEngine.COTTEN, "p", base(DnsEngine.COTTEN).copy(cotten = cotten))
        val pairs = problems.map { it.kind to it.field }.toSet()
        assertTrue(DnsProblemKind.RATE_LIMIT_UNSUPPORTED to DnsField.COTTEN_RATE_LIMIT in pairs)
        assertTrue(DnsProblemKind.DOMAIN_COUNT to DnsField.COTTEN_STANDBY_DOMAINS in pairs)
        assertTrue(DnsProblemKind.HOLD_STEP to DnsField.COTTEN_MAX_HOLD in pairs)
        assertTrue(DnsProblemKind.MAX_QNAME_TOO_SMALL to DnsField.COTTEN_MAX_QNAME in pairs)
        assertTrue(DnsProblemKind.FEC_RANGE to DnsField.COTTEN_MAX_FEC_DATA in pairs)
        assertTrue(DnsProblemKind.FEC_RANGE to DnsField.COTTEN_MAX_FEC_PARITY in pairs)
        assertTrue(DnsProblemKind.COUNTRY_INVALID to DnsField.COTTEN_MAX_DISCOVERY_COUNTRY in pairs)
        assertTrue(DnsProblemKind.RESOLVER_INVALID to DnsField.COTTEN_MAX_DISCOVERY_CANDIDATES in pairs)
        assertTrue(DnsProblemKind.TOO_LONG to DnsField.COTTEN_MAX_DISCOVERY_NETWORK_ID in pairs)
        assertTrue(DnsProblemKind.RANGE to DnsField.COTTEN_MAX_DNS_PADDING in pairs)
        assertTrue(DnsProblemKind.PADDING_NEEDS_ENCRYPTED_TRANSPORT to DnsField.COTTEN_MAX_DNS_PADDING in pairs)
        assertTrue(DnsProblemKind.RANGE to DnsField.COTTEN_MAX_FAILOVER in pairs)
        assertTrue(DnsProblemKind.RANGE to DnsField.COTTEN_MAX_ANSWER in pairs)
        assertTrue(DnsProblemKind.RANGE to DnsField.COTTEN_MAX_PATH_WINDOW in pairs)
        assertTrue(DnsProblemKind.RANGE to DnsField.COTTEN_MAX_INFLIGHT in pairs)
        assertTrue(DnsProblemKind.RANGE to DnsField.COTTEN_MAX_SESSION_IDLE in pairs)
        assertTrue(DnsProblemKind.RANGE to DnsField.COTTEN_MAX_DISCOVERY_WANT in pairs)
        assertTrue(DnsProblemKind.RANGE to DnsField.COTTEN_MAX_DISCOVERY_CONCURRENCY in pairs)
        assertTrue(DnsProblemKind.RANGE to DnsField.COTTEN_MAX_DISCOVERY_PACE in pairs)
        assertTrue(DnsProblemKind.RANGE to DnsField.COTTEN_MAX_DISCOVERY_SAMPLE in pairs)
    }

    @Test
    fun `cottenmax accepts a valid encrypted padded profile`() {
        val cotten = CottenOptions(
            tunnelMode = "cottenmax",
            transport = "doh",
            max = CottenMaxOptions(
                holdMs = 600,
                fecDownloadEnabled = true,
                dnsPaddingBlockSize = 128,
                discoveryEnabled = true,
                discoveryCountry = "IR",
                discoveryCandidates = "9.9.9.9",
                standbyDomains = "b.example.com",
                labelCountJitter = true,
            ),
        )
        val problems = DnsProfileValidator.validate(DnsEngine.COTTEN, "p", base(DnsEngine.COTTEN).copy(cotten = cotten))
        assertTrue(problems.isEmpty(), problems.toString())
    }

    @Test
    fun `soar required fields and zone rules`() {
        val pubkey = Base64.getEncoder().encodeToString(ByteArray(32) { 1 })
        var problems = DnsProfileValidator.validate(DnsEngine.SOAR, " ", DnsProfileOptions())
        assertTrue(problems.any { it.kind == DnsProblemKind.NAME_REQUIRED })
        assertTrue(problems.any { it.kind == DnsProblemKind.DOMAIN_REQUIRED && it.field == DnsField.ZONE })
        assertTrue(problems.any { it.kind == DnsProblemKind.PUBLIC_KEY_REQUIRED })

        problems = DnsProfileValidator.validate(
            DnsEngine.SOAR, "p",
            DnsProfileOptions(domains = "a.example.com, b.example.com", encryptionKey = pubkey),
        )
        assertTrue(problems.any { it.kind == DnsProblemKind.SINGLE_ZONE_REQUIRED })

        problems = DnsProfileValidator.validate(
            DnsEngine.SOAR, "p",
            DnsProfileOptions(domains = "localhost", encryptionKey = pubkey),
        )
        assertTrue(problems.any { it.kind == DnsProblemKind.ZONE_INVALID })

        problems = DnsProfileValidator.validate(
            DnsEngine.SOAR, "p",
            DnsProfileOptions(domains = "-bad.example.com", encryptionKey = pubkey),
        )
        assertTrue(problems.any { it.kind == DnsProblemKind.ZONE_INVALID })

        // Too long for the safe query name (101).
        val longZone = "a".repeat(50) + ".example.com"
        problems = DnsProfileValidator.validate(
            DnsEngine.SOAR, "p",
            DnsProfileOptions(domains = longZone, encryptionKey = pubkey),
        )
        assertTrue(problems.any { it.kind == DnsProblemKind.ZONE_TOO_LONG })

        // A longer safe query name allows the same zone.
        problems = DnsProfileValidator.validate(
            DnsEngine.SOAR, "p",
            DnsProfileOptions(domains = longZone, encryptionKey = pubkey, soar = SoarOptions(safeQName = 200)),
        )
        assertTrue(problems.isEmpty(), problems.toString())
    }

    @Test
    fun `soar public key must be base64 of 32 bytes`() {
        var problems = DnsProfileValidator.validate(
            DnsEngine.SOAR, "p",
            DnsProfileOptions(domains = "t.example.com", encryptionKey = "not base64 !!"),
        )
        assertTrue(problems.any { it.kind == DnsProblemKind.PUBLIC_KEY_INVALID && it.field == DnsField.PUBLIC_KEY })
        problems = DnsProfileValidator.validate(
            DnsEngine.SOAR, "p",
            DnsProfileOptions(
                domains = "t.example.com",
                encryptionKey = Base64.getEncoder().encodeToString(ByteArray(31)),
            ),
        )
        assertTrue(problems.any { it.kind == DnsProblemKind.PUBLIC_KEY_INVALID })
        val unpadded = Base64.getEncoder().encodeToString(ByteArray(32) { 5 }).trimEnd('=')
        val normalized = DnsPublicKey.normalize(unpadded)
        assertNotNull(normalized)
        assertEquals(44, normalized!!.length)
    }

    @Test
    fun `soar resolver discovery and ranges are validated`() {
        val pubkey = Base64.getEncoder().encodeToString(ByteArray(32) { 2 })
        val options = DnsProfileOptions(
            domains = "t.example.com",
            encryptionKey = pubkey,
            soar = SoarOptions(
                transport = "bad",
                discovery = false,
                country = "IRN",
                discoveryWant = 0,
                discoveryConcurrency = 99,
                discoveryPaceMs = 1,
                discoveryCandidates = "bad",
                resolvers = "",
                safeQName = 300,
                maxQName = 10,
                maxAnswer = 1,
                holdMs = 10,
                maxInflight = 1,
                maxPathWindow = 1,
                maxStreams = 1,
                streamWindowKiB = 1,
                sendBufferKiB = 1,
                sessionIdleSeconds = 1,
                dialTimeoutSeconds = 1,
            ),
        )
        val pairs = DnsProfileValidator.validate(DnsEngine.SOAR, "p", options).map { it.kind to it.field }.toSet()
        assertTrue(DnsProblemKind.DISCOVERY_OR_RESOLVER_REQUIRED to DnsField.SOAR_RESOLVERS in pairs)
        assertTrue(DnsProblemKind.COUNTRY_INVALID to DnsField.SOAR_COUNTRY in pairs)
        assertTrue(DnsProblemKind.RESOLVER_INVALID to DnsField.SOAR_DISCOVERY_CANDIDATES in pairs)
        listOf(
            DnsField.SOAR_SAFE_QNAME, DnsField.SOAR_DISCOVERY_WANT, DnsField.SOAR_DISCOVERY_CONCURRENCY,
            DnsField.SOAR_DISCOVERY_PACE, DnsField.SOAR_MAX_ANSWER, DnsField.SOAR_HOLD, DnsField.SOAR_MAX_INFLIGHT,
            DnsField.SOAR_MAX_PATH_WINDOW, DnsField.SOAR_MAX_STREAMS, DnsField.SOAR_STREAM_WINDOW,
            DnsField.SOAR_SEND_BUFFER, DnsField.SOAR_SESSION_IDLE, DnsField.SOAR_DIAL_TIMEOUT,
        ).forEach { field -> assertTrue(DnsProblemKind.RANGE to field in pairs, "missing range for $field") }
    }

    @Test
    fun `soar can run from explicit resolvers without discovery`() {
        val pubkey = Base64.getEncoder().encodeToString(ByteArray(32) { 2 })
        val options = DnsProfileOptions(
            domains = "t.example.com",
            encryptionKey = pubkey,
            soar = SoarOptions(discovery = false, resolvers = "8.8.8.8\n1.1.1.1:5353", country = ""),
        )
        assertTrue(DnsProfileValidator.validate(DnsEngine.SOAR, "p", options).isEmpty())
    }
}

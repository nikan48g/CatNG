package com.v2ray.ang.core

import com.google.gson.JsonParser
import com.v2ray.ang.dto.CottenMaxOptions
import com.v2ray.ang.dto.CottenOptions
import com.v2ray.ang.dto.DnsOptionValues
import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.dto.SoarOptions
import com.v2ray.ang.enums.DnsEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Base64

class DnsConfigRendererTest {

    private val pubkey = Base64.getEncoder().encodeToString(ByteArray(32) { 7 })

    @Test
    fun `storm toml carries the engine keys and escapes strings`() {
        val options = DnsProfileOptions(
            domains = "a.example.com, b.example.com",
            encryptionKey = "k\"ey\\1\n2",
            encryptionMethod = 2,
        )
        val toml = DnsConfigRenderer.renderToml(DnsEngine.STORM, options, 10820)
        assertTrue(toml.contains("DOMAINS = [\"a.example.com\", \"b.example.com\"]"))
        assertTrue(toml.contains("ENCRYPTION_KEY = \"k\\\"ey\\\\1\\n2\""))
        assertTrue(toml.contains("DATA_ENCRYPTION_METHOD = 2"))
        assertTrue(toml.contains("PROTOCOL_TYPE = \"SOCKS5\""))
        assertTrue(toml.contains("LISTEN_IP = \"127.0.0.1\""))
        assertTrue(toml.contains("LISTEN_PORT = 10820"))
        assertTrue(toml.contains("SOCKS5_AUTH = false"))
        assertTrue(toml.contains("LOCAL_DNS_ENABLED = false"))
        assertTrue(toml.contains("LOCAL_DNS_CACHE_PERSIST_TO_FILE = false"))
        assertTrue(toml.contains("LOG_TO_FILE = false"))
        assertTrue(toml.contains("LOG_DIR = \"logs\""))
        assertTrue(toml.contains("STARTUP_MODE = \"resolvers\""))
        assertTrue(toml.contains("LOG_LEVEL = \"INFO\""))
        assertFalse(toml.contains("TUNNEL_MODE"))
        assertFalse(toml.contains("CONFIG_PRESET"))
    }

    @Test
    fun `master toml omits keys its config does not have`() {
        val toml = DnsConfigRenderer.renderToml(
            DnsEngine.MASTER,
            DnsProfileOptions(domains = "example.com", encryptionKey = "key"),
            10820,
        )
        assertTrue(toml.contains("DOMAINS = [\"example.com\"]"))
        assertFalse(toml.contains("STARTUP_MODE"))
        assertFalse(toml.contains("LOG_TO_FILE"))
        assertFalse(toml.contains("LOG_DIR"))
        assertFalse(toml.contains("TERMINAL_UI"))
        assertFalse(toml.contains("TUNNEL_MODE"))
    }

    @Test
    fun `cotten legacy omits preset controlled keys and cottenmax block`() {
        val cotten = CottenOptions(
            configPreset = "speed",
            tunnelMode = "legacy",
            transport = "preset",
            qnameLabelLength = 0,
            queryTypes = "",
            queryRateLimit = 8,
            queryRateScope = "resolver",
            timingJitter = 0.15,
            max = CottenMaxOptions(holdMs = 700, discoveryEnabled = true, discoveryCountry = "ir", discoveryCacheEnabled = true),
        )
        val toml = DnsConfigRenderer.renderToml(
            DnsEngine.COTTEN,
            DnsProfileOptions(domains = "example.com", encryptionKey = "k", cotten = cotten),
            10820,
        )
        assertTrue(toml.contains("TUNNEL_MODE = \"legacy\""))
        assertTrue(toml.contains("CONFIG_PRESET = \"speed\""))
        assertTrue(toml.contains("TERMINAL_UI = \"plain\""))
        assertTrue(toml.contains("STARTUP_MODE = \"resolvers\""))
        assertTrue(toml.contains("RESOLVER_IP_MODE = \"auto\""))
        assertFalse(toml.contains("RESOLVER_TRANSPORT"))
        assertFalse(toml.contains("QNAME_LABEL_LENGTH"))
        assertFalse(toml.contains("QUERY_TYPES"))
        assertTrue(toml.contains("RESOLVER_RATE_LIMIT_ENABLED = true"))
        assertTrue(toml.contains("QUERY_RATE_LIMIT_PER_RESOLVER_PER_SECOND = 8.0"))
        assertTrue(toml.contains("QUERY_RATE_LIMIT_BURST = 1"))
        assertTrue(toml.contains("QUERY_TIMING_JITTER = 0.15"))
        assertTrue(toml.contains("MTU_BACKGROUND_PARALLELISM = 1"))
        assertTrue(toml.contains("RESOLVER_DOT_PORT = 853"))
        assertTrue(toml.contains("RESOLVER_DOH_PORT = 443"))
        assertTrue(toml.contains("RESOLVER_DOH_PATH = \"/dns-query\""))
        assertFalse(toml.contains("COTTENMAX_HOLD_MILLISECONDS"))
        assertFalse(toml.contains("STANDBY_DOMAINS"))
        assertFalse(toml.contains("RESOLVER_DISCOVERY_ENABLED"))
    }

    @Test
    fun `cotten overrides and cottenmax block are rendered`() {
        val cotten = CottenOptions(
            configPreset = "tcp-survival",
            tunnelMode = "cottenmax",
            transport = "doh",
            ipMode = "ipv4",
            queryTypes = "txt, https",
            qnameLabelLength = 42,
            rateLimitEnabled = false,
            timingJitter = 0.0,
            backgroundScanParallelism = 3,
            resolverTlsServerName = "dns.example.com",
            resolverTlsPin = "pin",
            resolverDohPath = "/custom",
            max = CottenMaxOptions(
                holdMs = 700,
                fecDownloadEnabled = true,
                fecDataShards = 6,
                fecParityShards = 2,
                failoverAfterMs = 4000,
                safeQName = 120,
                maxQName = 200,
                maxAnswer = 1000,
                maxPathWindow = 64,
                maxInflight = 512,
                qnameLossGuard = true,
                sessionIdleMs = 60000,
                standbyDomains = "b.example.com, example.com",
                discoveryEnabled = true,
                discoveryCountry = "IR",
                discoveryCandidates = "9.9.9.9, 1.1.1.1",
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
        )
        val toml = DnsConfigRenderer.renderToml(
            DnsEngine.COTTEN,
            DnsProfileOptions(domains = "example.com", encryptionKey = "k", cotten = cotten),
            10820,
        )
        assertTrue(toml.contains("RESOLVER_TRANSPORT = \"doh\""))
        assertTrue(toml.contains("RESOLVER_IP_MODE = \"ipv4\""))
        assertTrue(toml.contains("QUERY_TYPES = [\"TXT\", \"HTTPS\"]"))
        assertTrue(toml.contains("QNAME_LABEL_LENGTH = 42"))
        assertTrue(toml.contains("RESOLVER_RATE_LIMIT_ENABLED = false"))
        assertFalse(toml.contains("QUERY_RATE_LIMIT_PER_SECOND"))
        assertTrue(toml.contains("RESOLVER_TLS_SERVER_NAME = \"dns.example.com\""))
        assertTrue(toml.contains("RESOLVER_TLS_PIN = \"pin\""))
        assertTrue(toml.contains("RESOLVER_DOH_PATH = \"/custom\""))
        assertTrue(toml.contains("STANDBY_DOMAINS = [\"b.example.com\"]"))
        assertTrue(toml.contains("COTTENMAX_HOLD_MILLISECONDS = 700"))
        assertTrue(toml.contains("COTTENMAX_FEC_DOWNLOAD_ENABLED = true"))
        assertTrue(toml.contains("COTTENMAX_FEC_DATA_SHARDS = 6"))
        assertTrue(toml.contains("COTTENMAX_FEC_PARITY_SHARDS = 2"))
        assertTrue(toml.contains("COTTENMAX_FAILOVER_AFTER_MILLISECONDS = 4000"))
        assertTrue(toml.contains("COTTENMAX_SAFE_QNAME = 120"))
        assertTrue(toml.contains("COTTENMAX_MAX_QNAME = 200"))
        assertTrue(toml.contains("COTTENMAX_MAX_ANSWER = 1000"))
        assertTrue(toml.contains("COTTENMAX_MAX_PATH_WINDOW = 64"))
        assertTrue(toml.contains("COTTENMAX_MAX_INFLIGHT = 512"))
        assertTrue(toml.contains("COTTENMAX_QNAME_LOSS_GUARD = true"))
        assertTrue(toml.contains("COTTENMAX_SESSION_IDLE_MILLISECONDS = 60000"))
        assertTrue(toml.contains("QNAME_LABEL_COUNT_JITTER = true"))
        assertTrue(toml.contains("DNS_PADDING_BLOCK_SIZE = 128"))
        assertTrue(toml.contains("RESOLVER_HTTP3_FALLBACK = true"))
        assertTrue(toml.contains("RESOLVER_DISCOVERY_ENABLED = true"))
        assertTrue(toml.contains("RESOLVER_DISCOVERY_COUNTRY = \"ir\""))
        assertTrue(toml.contains("RESOLVER_DISCOVERY_SAMPLE_RANGES = 64"))
        assertTrue(toml.contains("RESOLVER_DISCOVERY_CANDIDATES = [\"9.9.9.9\", \"1.1.1.1\"]"))
        assertTrue(toml.contains("RESOLVER_DISCOVERY_WANT = 8"))
        assertTrue(toml.contains("RESOLVER_DISCOVERY_CONCURRENCY = 4"))
        assertTrue(toml.contains("RESOLVER_DISCOVERY_PACE_MILLISECONDS = 500"))
        assertTrue(toml.contains("RESOLVER_DISCOVERY_NETWORK_ID = \"net1\""))
        assertTrue(toml.contains("RESOLVER_DISCOVERY_CACHE_FILE = \"discovery_cache.txt\""))
    }

    @Test
    fun `resolver file uses defaults when blank and honours a custom list`() {
        val defaults = DnsConfigRenderer.renderResolvers(DnsProfileOptions())
        DnsOptionValues.defaultResolvers.forEach { assertTrue(defaults.lines().contains(it), it) }
        assertTrue(defaults.startsWith("# CatNG DNS resolvers"))
        val custom = DnsConfigRenderer.renderResolvers(DnsProfileOptions(resolvers = "9.9.9.9\n1.1.1.1:5353"))
        assertEquals("# CatNG DNS resolvers\n9.9.9.9\n1.1.1.1:5353\n", custom)
    }

    @Test
    fun `soar json matches the wrapper schema`() {
        val options = DnsProfileOptions(
            domains = "T.Example.COM.",
            encryptionKey = pubkey.trimEnd('='),
            soar = SoarOptions(
                transport = "only",
                discovery = true,
                country = "IR",
                discoveryWant = 4,
                discoveryConcurrency = 3,
                discoveryPaceMs = 700,
                discoveryCandidates = "9.9.9.9",
                discoverySampleRanges = 12,
                discoveryCache = true,
                resolvers = "8.8.8.8\n1.1.1.1:5353",
                safeQName = 120,
                maxQName = 200,
                maxAnswer = 1000,
                holdMs = 600,
                maxInflight = 64,
                maxPathWindow = 16,
                maxStreams = 32,
                streamWindowKiB = 128,
                sendBufferKiB = 48,
                sessionIdleSeconds = 60,
                dialTimeoutSeconds = 30,
            ),
        )
        val json = JsonParser.parseString(DnsConfigRenderer.renderSoarJson(options, 10820, "/cache/soar.txt")).asJsonObject
        assertEquals("127.0.0.1:10820", json.get("listen").asString)
        assertEquals("t.example.com", json.get("zone").asString)
        assertEquals(pubkey, json.get("publicKey").asString)
        assertEquals(2, json.getAsJsonArray("resolvers").size())
        assertEquals("8.8.8.8", json.getAsJsonArray("resolvers")[0].asString)
        assertEquals("1.1.1.1:5353", json.getAsJsonArray("resolvers")[1].asString)
        val discovery = json.getAsJsonObject("discovery")
        assertEquals(true, discovery.get("enabled").asBoolean)
        assertEquals("IR", discovery.get("country").asString)
        assertEquals(4, discovery.get("want").asInt)
        assertEquals(3, discovery.get("concurrency").asInt)
        assertEquals(700, discovery.get("paceMs").asInt)
        assertEquals(12, discovery.get("sampleRanges").asInt)
        assertEquals("9.9.9.9", discovery.getAsJsonArray("candidates")[0].asString)
        assertEquals("/cache/soar.txt", discovery.get("cacheFile").asString)
        assertEquals("only", json.get("tcp").asString)
        assertEquals(120, json.get("safeQName").asInt)
        assertEquals(200, json.get("maxQName").asInt)
        assertEquals(1000, json.get("maxAnswer").asInt)
        assertEquals(600, json.get("holdMs").asInt)
        assertEquals(64, json.get("maxInflight").asInt)
        assertEquals(16, json.get("maxPathWindow").asInt)
        assertEquals(32, json.get("maxStreams").asInt)
        assertEquals(128, json.get("streamWindowKiB").asInt)
        assertEquals(48, json.get("sendBufferKiB").asInt)
        assertEquals(60, json.get("sessionIdleSeconds").asInt)
        assertEquals(30, json.get("dialTimeoutSeconds").asInt)
        // Cache file is omitted when discovery is off or caching is disabled.
        val noCache = JsonParser.parseString(
            DnsConfigRenderer.renderSoarJson(options.copy(soar = options.soar.copy(discovery = false)), 10820, "/cache/soar.txt")
        ).asJsonObject.getAsJsonObject("discovery")
        assertEquals("", noCache.get("cacheFile").asString)
    }
}

package com.v2ray.ang.core

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.v2ray.ang.dto.CottenOptions
import com.v2ray.ang.dto.DnsOptionValues
import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.enums.DnsEngine
import java.math.BigDecimal
import java.util.Locale

/**
 * Renders the configuration files the bundled DNS engines read. Master/Storm/Cotten receive a
 * minimal TOML of upstream option names plus a resolver list; Soar receives CatNG's own JSON
 * configuration for the `soar-client` wrapper. No WhiteDNS configuration format is used.
 */
object DnsConfigRenderer {

    fun renderToml(engine: DnsEngine, options: DnsProfileOptions, port: Int): String {
        require(engine != DnsEngine.SOAR) { "Soar uses its JSON configuration" }
        val normalized = options.normalized()
        val domains = DnsProfileOptions.normalizeDomains(normalized.domains)
        val out = StringBuilder()
        fun line(key: String, value: String) {
            out.append(key).append(" = ").append(value).append('\n')
        }
        line("DOMAINS", tomlArray(domains))
        if (engine == DnsEngine.COTTEN) {
            val c = normalized.cotten
            line("TUNNEL_MODE", tomlString(c.tunnelMode))
            line("CONFIG_PRESET", tomlString(c.configPreset))
        }
        line("DATA_ENCRYPTION_METHOD", normalized.encryptionMethod.toString())
        line("ENCRYPTION_KEY", tomlString(normalized.encryptionKey))
        line("PROTOCOL_TYPE", tomlString("SOCKS5"))
        line("LISTEN_IP", tomlString("127.0.0.1"))
        line("LISTEN_PORT", port.toString())
        line("SOCKS5_AUTH", "false")
        line("LOCAL_DNS_ENABLED", "false")
        line("LOCAL_DNS_CACHE_PERSIST_TO_FILE", "false")
        line("LOG_LEVEL", tomlString("INFO"))
        if (engine == DnsEngine.STORM || engine == DnsEngine.COTTEN) {
            line("LOG_TO_FILE", "false")
            line("LOG_DIR", tomlString("logs"))
            line("STARTUP_MODE", tomlString("resolvers"))
        }
        if (engine == DnsEngine.COTTEN) appendCotten(out, normalized.cotten, domains)
        return out.toString()
    }

    private fun appendCotten(out: StringBuilder, c: CottenOptions, activeDomains: List<String>) {
        fun line(key: String, value: String) {
            out.append(key).append(" = ").append(value).append('\n')
        }
        line("TERMINAL_UI", tomlString("plain"))
        line("RESOLVER_IP_MODE", tomlString(c.ipMode))
        if (c.transport != "preset") line("RESOLVER_TRANSPORT", tomlString(c.transport))
        if (c.qnameLabelLength > 0) line("QNAME_LABEL_LENGTH", c.qnameLabelLength.toString())
        val queryTypes = CottenOptions.normalizeQueryTypes(c.queryTypes)
        if (queryTypes.isNotEmpty()) line("QUERY_TYPES", tomlArray(queryTypes.split(',')))
        line("RESOLVER_RATE_LIMIT_ENABLED", c.rateLimitEnabled.toString())
        if (c.queryRateLimit > 0) {
            val key = when (c.queryRateScope) {
                "resolver" -> "QUERY_RATE_LIMIT_PER_RESOLVER_PER_SECOND"
                "domain" -> "QUERY_RATE_LIMIT_PER_DOMAIN_PER_SECOND"
                else -> "QUERY_RATE_LIMIT_PER_SECOND"
            }
            line(key, tomlDouble(c.queryRateLimit.toDouble()))
            line("QUERY_RATE_LIMIT_BURST", c.queryRateBurst.toString())
        }
        line("QUERY_TIMING_JITTER", tomlDouble(c.timingJitter))
        line("MTU_BACKGROUND_PARALLELISM", c.backgroundScanParallelism.toString())
        if (c.resolverTlsServerName.isNotEmpty()) line("RESOLVER_TLS_SERVER_NAME", tomlString(c.resolverTlsServerName))
        if (c.resolverTlsPin.isNotEmpty()) line("RESOLVER_TLS_PIN", tomlString(c.resolverTlsPin))
        line("RESOLVER_DOT_PORT", c.resolverDotPort.toString())
        line("RESOLVER_DOH_PORT", c.resolverDohPort.toString())
        line("RESOLVER_DOH_PATH", tomlString(c.resolverDohPath))
        if (c.tunnelMode != "cottenmax") return

        val m = c.max
        val standby = DnsProfileOptions.normalizeDomains(m.standbyDomains).filterNot { it in activeDomains }
        line("STANDBY_DOMAINS", tomlArray(standby))
        line("COTTENMAX_HOLD_MILLISECONDS", m.holdMs.toString())
        line("COTTENMAX_FEC_DOWNLOAD_ENABLED", m.fecDownloadEnabled.toString())
        line("COTTENMAX_FEC_DATA_SHARDS", m.fecDataShards.toString())
        line("COTTENMAX_FEC_PARITY_SHARDS", m.fecParityShards.toString())
        line("COTTENMAX_FAILOVER_AFTER_MILLISECONDS", m.failoverAfterMs.toString())
        line("COTTENMAX_SAFE_QNAME", m.safeQName.toString())
        line("COTTENMAX_MAX_QNAME", m.maxQName.toString())
        line("COTTENMAX_MAX_ANSWER", m.maxAnswer.toString())
        line("COTTENMAX_MAX_PATH_WINDOW", m.maxPathWindow.toString())
        line("COTTENMAX_MAX_INFLIGHT", m.maxInflight.toString())
        line("COTTENMAX_QNAME_LOSS_GUARD", m.qnameLossGuard.toString())
        line("COTTENMAX_SESSION_IDLE_MILLISECONDS", m.sessionIdleMs.toString())
        line("QNAME_LABEL_COUNT_JITTER", m.labelCountJitter.toString())
        line("DNS_PADDING_BLOCK_SIZE", m.dnsPaddingBlockSize.toString())
        line("RESOLVER_HTTP3_FALLBACK", m.http3Fallback.toString())
        line("RESOLVER_DISCOVERY_ENABLED", m.discoveryEnabled.toString())
        line("RESOLVER_DISCOVERY_COUNTRY", tomlString(m.discoveryCountry.lowercase(Locale.ROOT)))
        line("RESOLVER_DISCOVERY_SAMPLE_RANGES", m.discoverySampleRanges.toString())
        line("RESOLVER_DISCOVERY_CANDIDATES", tomlArray(DnsResolvers.parse(m.discoveryCandidates)))
        line("RESOLVER_DISCOVERY_WANT", m.discoveryWant.toString())
        line("RESOLVER_DISCOVERY_CONCURRENCY", m.discoveryConcurrency.toString())
        line("RESOLVER_DISCOVERY_PACE_MILLISECONDS", m.discoveryPaceMs.toString())
        line("RESOLVER_DISCOVERY_NETWORK_ID", tomlString(m.discoveryNetworkId))
        val cacheFile = if (m.discoveryEnabled && m.discoveryCacheEnabled) "discovery_cache.txt" else ""
        line("RESOLVER_DISCOVERY_CACHE_FILE", tomlString(cacheFile))
    }

    /** The resolver file of Master/Storm/Cotten: the profile's list, or well-known public resolvers. */
    fun renderResolvers(options: DnsProfileOptions): String {
        val entries = DnsResolvers.parse(options.resolvers).ifEmpty { DnsOptionValues.defaultResolvers }
        return buildString {
            append("# CatNG DNS resolvers\n")
            entries.forEach { append(it).append('\n') }
        }
    }

    /** JSON configuration for CatNG's `soar-client` wrapper (the bundled Soar client library). */
    fun renderSoarJson(options: DnsProfileOptions, port: Int, cacheFile: String? = null): String {
        val normalized = options.normalized()
        val s = normalized.soar
        val zone = DnsProfileOptions.normalizeDomains(normalized.domains).firstOrNull().orEmpty()
        val discovery = JsonObject().apply {
            addProperty("enabled", s.discovery)
            addProperty("country", s.country)
            add("candidates", stringArray(DnsResolvers.parse(s.discoveryCandidates)))
            addProperty("sampleRanges", s.discoverySampleRanges)
            addProperty("want", s.discoveryWant)
            addProperty("concurrency", s.discoveryConcurrency)
            addProperty("paceMs", s.discoveryPaceMs)
            addProperty("cacheFile", if (s.discovery && s.discoveryCache) cacheFile.orEmpty() else "")
        }
        val root = JsonObject().apply {
            addProperty("listen", "127.0.0.1:$port")
            addProperty("zone", zone)
            addProperty("publicKey", DnsPublicKey.normalize(normalized.encryptionKey) ?: normalized.encryptionKey)
            add("resolvers", stringArray(DnsResolvers.parse(s.resolvers)))
            add("discovery", discovery)
            addProperty("safeQName", s.safeQName)
            addProperty("maxQName", s.maxQName)
            addProperty("maxAnswer", s.maxAnswer)
            addProperty("holdMs", s.holdMs)
            addProperty("maxInflight", s.maxInflight)
            addProperty("maxPathWindow", s.maxPathWindow)
            addProperty("maxStreams", s.maxStreams)
            addProperty("streamWindowKiB", s.streamWindowKiB)
            addProperty("sendBufferKiB", s.sendBufferKiB)
            addProperty("sessionIdleSeconds", s.sessionIdleSeconds)
            addProperty("dialTimeoutSeconds", s.dialTimeoutSeconds)
            addProperty("tcp", s.transport)
        }
        return root.toString()
    }

    private fun stringArray(values: List<String>) = JsonArray().apply { values.forEach { add(it) } }

    fun tomlString(value: String): String = buildString {
        append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20 || ch.code == 0x7f) append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
        append('"')
    }

    private fun tomlArray(values: List<String>): String =
        "[" + values.joinToString(", ") { tomlString(it) } + "]"

    private fun tomlDouble(value: Double): String {
        val text = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
        return if (text.contains('.')) text else "$text.0"
    }
}

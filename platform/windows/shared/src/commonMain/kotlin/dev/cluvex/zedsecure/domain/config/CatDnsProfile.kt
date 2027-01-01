@file:OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)

package dev.cluvex.zedsecure.domain.config

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * CatNG's four DNS tunnel engines: MasterDNS, StormDNS, CottenDNS and Soar.
 *
 * Master, Storm and Cotten are forks of the same client and read a TOML configuration plus a
 * resolver list; Soar runs through CatNG's `soar-client` wrapper and reads a JSON configuration.
 * The settings mirror the Android app's [com.v2ray.ang.dto.DnsProfileOptions] so a profile shared
 * with the Android app behaves the same here.
 */
@Serializable
data class CatDnsProfile(
    val engine: String = ENGINE_MASTER,
    val domains: String = "",
    val encryptionKey: String = "",
    val encryptionMethod: Int = 1,
    val resolvers: String = "",
    val cottenPreset: String = "default",
    val cottenTunnelMode: String = "legacy",
    val cottenTransport: String = "preset",
    val cottenIpMode: String = "auto",
    val soarTransport: String = "auto",
    val soarDiscovery: Boolean = true,
    val soarCountry: String = "IR",
) {
    val engineId: String get() = normalizeEngine(engine)

    val engineTitle: String
        get() = when (engineId) {
            ENGINE_STORM -> "StormDNS"
            ENGINE_COTTEN -> "CottenDNS"
            ENGINE_SOAR -> "Soar"
            else -> "MasterDNS"
        }

    val isSoar: Boolean get() = engineId == ENGINE_SOAR

    val isCotten: Boolean get() = engineId == ENGINE_COTTEN

    fun normalized(): CatDnsProfile = copy(
        engine = engineId,
        domains = normalizeDomains(domains).joinToString(", "),
        encryptionKey = encryptionKey.trim(),
        encryptionMethod = encryptionMethod.coerceIn(0, 5),
        resolvers = parseResolvers(resolvers).joinToString("\n"),
        cottenPreset = cottenPreset.trim().lowercase().takeIf { it in COTTEN_PRESETS } ?: "default",
        cottenTunnelMode = cottenTunnelMode.trim().lowercase().takeIf { it in COTTEN_MODES } ?: "legacy",
        cottenTransport = cottenTransport.trim().lowercase().takeIf { it in COTTEN_TRANSPORTS } ?: "preset",
        cottenIpMode = cottenIpMode.trim().lowercase().takeIf { it in COTTEN_IP_MODES } ?: "auto",
        soarTransport = soarTransport.trim().lowercase().takeIf { it in SOAR_TRANSPORTS } ?: "auto",
        soarCountry = soarCountry.trim().uppercase().takeIf { it.length == 2 && it.all { c -> c in 'A'..'Z' } } ?: "",
    )

    val domainList: List<String> get() = normalizeDomains(domains)

    val resolverList: List<String> get() = parseResolvers(resolvers)

    /** Why the profile cannot start, or null when it is valid. */
    val problem: String?
        get() {
            val id = engineId
            val list = domainList
            if (list.isEmpty()) return "A tunnel domain is required"
            if (list.any { !isValidDomainName(it) }) return "The tunnel domain is not a valid domain name"
            if (encryptionKey.isBlank()) {
                return if (id == ENGINE_SOAR) "The Soar public key is required" else "The encryption key is required"
            }
            if (id == ENGINE_SOAR) {
                if (list.size != 1) return "Soar uses one tunnel zone"
                if (soarPublicKeyOrNull() == null) return "The Soar public key must be a base64 Ed25519 key (32 bytes)"
                return null
            }
            if (encryptionMethod !in 0..5) return "The encryption method must be from 0 to 5"
            if (resolverList.any { it.any(Char::isWhitespace) }) return "A resolver entry has spaces"
            return null
        }

    val isValid: Boolean get() = problem == null

    fun soarPublicKeyOrNull(): String? {
        val raw = encryptionKey.trim()
        if (raw.isEmpty()) return null
        val padded = raw + "=".repeat((4 - raw.length % 4) % 4)
        val bytes = runCatching { kotlin.io.encoding.Base64.decode(padded) }.getOrNull() ?: return null
        if (bytes.size != 32) return null
        return kotlin.io.encoding.Base64.encode(bytes)
    }

    /** The configuration file name the engine reads. */
    fun configFileName(): String = if (isSoar) "soar_client.json" else "client_config.toml"

    /** The resolver file name for Master/Storm/Cotten; Soar carries resolvers in its JSON. */
    fun resolversFileName(): String = "client_resolvers.txt"

    /** TOML for MasterDNS, StormDNS and CottenDNS, matching CatNG's Android DnsConfigRenderer. */
    fun renderToml(listenPort: Int): String {
        require(!isSoar) { "Soar uses its JSON configuration" }
        val id = engineId
        val out = StringBuilder()
        fun line(key: String, value: String) {
            out.append(key).append(" = ").append(value).append('\n')
        }
        line("DOMAINS", tomlArray(domainList))
        if (id == ENGINE_COTTEN) {
            line("TUNNEL_MODE", tomlString(cottenTunnelMode.trim().lowercase().ifBlank { "legacy" }))
            line("CONFIG_PRESET", tomlString(cottenPreset.trim().lowercase().ifBlank { "default" }))
        }
        line("DATA_ENCRYPTION_METHOD", encryptionMethod.coerceIn(0, 5).toString())
        line("ENCRYPTION_KEY", tomlString(encryptionKey.trim()))
        line("PROTOCOL_TYPE", tomlString("SOCKS5"))
        line("LISTEN_IP", tomlString("127.0.0.1"))
        line("LISTEN_PORT", listenPort.toString())
        line("SOCKS5_AUTH", "false")
        line("LOCAL_DNS_ENABLED", "false")
        line("LOCAL_DNS_CACHE_PERSIST_TO_FILE", "false")
        line("LOG_LEVEL", tomlString("INFO"))
        if (id == ENGINE_STORM || id == ENGINE_COTTEN) {
            line("LOG_TO_FILE", "false")
            line("LOG_DIR", tomlString("logs"))
            line("STARTUP_MODE", tomlString("resolvers"))
        }
        if (id == ENGINE_COTTEN) appendCotten(out)
        return out.toString()
    }

    private fun appendCotten(out: StringBuilder) {
        fun line(key: String, value: String) {
            out.append(key).append(" = ").append(value).append('\n')
        }
        val mode = cottenTunnelMode.trim().lowercase().ifBlank { "legacy" }
        val transport = cottenTransport.trim().lowercase().ifBlank { "preset" }
        val ipMode = cottenIpMode.trim().lowercase().ifBlank { "auto" }
        line("TERMINAL_UI", tomlString("plain"))
        line("RESOLVER_IP_MODE", tomlString(ipMode))
        if (transport != "preset") line("RESOLVER_TRANSPORT", tomlString(transport))
        line("RESOLVER_RATE_LIMIT_ENABLED", "true")
        line("QUERY_TIMING_JITTER", "0.0")
        line("MTU_BACKGROUND_PARALLELISM", "1")
        line("RESOLVER_DOT_PORT", "853")
        line("RESOLVER_DOH_PORT", "443")
        line("RESOLVER_DOH_PATH", tomlString("/dns-query"))
        if (mode != "cottenmax") return

        line("STANDBY_DOMAINS", tomlArray(emptyList()))
        line("COTTENMAX_HOLD_MILLISECONDS", "500")
        line("COTTENMAX_FEC_DOWNLOAD_ENABLED", "false")
        line("COTTENMAX_FEC_DATA_SHARDS", "4")
        line("COTTENMAX_FEC_PARITY_SHARDS", "1")
        line("COTTENMAX_FAILOVER_AFTER_MILLISECONDS", "3000")
        line("COTTENMAX_SAFE_QNAME", "101")
        line("COTTENMAX_MAX_QNAME", "253")
        line("COTTENMAX_MAX_ANSWER", "1232")
        line("COTTENMAX_MAX_PATH_WINDOW", "256")
        line("COTTENMAX_MAX_INFLIGHT", "256")
        line("COTTENMAX_QNAME_LOSS_GUARD", "false")
        line("COTTENMAX_SESSION_IDLE_MILLISECONDS", "90000")
        line("QNAME_LABEL_COUNT_JITTER", "false")
        line("DNS_PADDING_BLOCK_SIZE", "0")
        line("RESOLVER_HTTP3_FALLBACK", "false")
        line("RESOLVER_DISCOVERY_ENABLED", "false")
        line("RESOLVER_DISCOVERY_COUNTRY", tomlString(""))
        line("RESOLVER_DISCOVERY_SAMPLE_RANGES", "0")
        line("RESOLVER_DISCOVERY_CANDIDATES", tomlArray(emptyList()))
        line("RESOLVER_DISCOVERY_WANT", "16")
        line("RESOLVER_DISCOVERY_CONCURRENCY", "16")
        line("RESOLVER_DISCOVERY_PACE_MILLISECONDS", "20")
        line("RESOLVER_DISCOVERY_NETWORK_ID", tomlString(""))
        line("RESOLVER_DISCOVERY_CACHE_FILE", tomlString(""))
    }

    /** The resolver file content for Master/Storm/Cotten. */
    fun renderResolvers(): String = buildString {
        append("# CatNG DNS resolvers\n")
        (resolverList.ifEmpty { DEFAULT_RESOLVERS }).forEach { append(it).append('\n') }
    }

    /** JSON configuration for CatNG's soar-client wrapper. */
    fun renderSoarJson(listenPort: Int, cacheFile: String = ""): String {
        require(isSoar) { "Only Soar uses the JSON configuration" }
        val zone = domainList.firstOrNull().orEmpty()
        val explicit = resolverList
        val discovery = JsonObject(mapOf(
            "enabled" to JsonPrimitive(soarDiscovery),
            "country" to JsonPrimitive(soarCountry),
            "candidates" to JsonArray(emptyList()),
            "sampleRanges" to JsonPrimitive(0),
            "want" to JsonPrimitive(2),
            "concurrency" to JsonPrimitive(2),
            "paceMs" to JsonPrimitive(1000),
            "cacheFile" to JsonPrimitive(if (soarDiscovery) cacheFile else ""),
        ))
        val root = JsonObject(mapOf(
            "listen" to JsonPrimitive("127.0.0.1:$listenPort"),
            "zone" to JsonPrimitive(zone),
            "publicKey" to JsonPrimitive(soarPublicKeyOrNull() ?: encryptionKey.trim()),
            "resolvers" to JsonArray(explicit.map { JsonPrimitive(it) }),
            "discovery" to discovery,
            "safeQName" to JsonPrimitive(101),
            "maxQName" to JsonPrimitive(253),
            "maxAnswer" to JsonPrimitive(1232),
            "holdMs" to JsonPrimitive(500),
            "maxInflight" to JsonPrimitive(128),
            "maxPathWindow" to JsonPrimitive(32),
            "maxStreams" to JsonPrimitive(128),
            "streamWindowKiB" to JsonPrimitive(256),
            "sendBufferKiB" to JsonPrimitive(64),
            "sessionIdleSeconds" to JsonPrimitive(90),
            "dialTimeoutSeconds" to JsonPrimitive(90),
            "tcp" to JsonPrimitive(soarTransport.ifBlank { "auto" }),
        ))
        return root.toString()
    }

    companion object {
        const val ENGINE_MASTER = "master"
        const val ENGINE_STORM = "storm"
        const val ENGINE_COTTEN = "cotten"
        const val ENGINE_SOAR = "soar"
        val ENGINES = listOf(ENGINE_MASTER, ENGINE_STORM, ENGINE_COTTEN, ENGINE_SOAR)
        val COTTEN_PRESETS = setOf("default", "speed", "survival", "tcp-survival")
        val COTTEN_MODES = setOf("legacy", "cottenmax")
        val COTTEN_TRANSPORTS = setOf("preset", "auto", "udp", "tcp", "dot", "doh", "doh3", "doq")
        val COTTEN_IP_MODES = setOf("auto", "dual", "ipv4", "ipv6")
        val SOAR_TRANSPORTS = setOf("auto", "on", "only", "off")
        val DEFAULT_RESOLVERS = listOf(
            "8.8.8.8", "8.8.4.4", "1.1.1.1", "1.0.0.1", "9.9.9.9", "149.112.112.112",
            "208.67.222.222", "208.67.220.220", "4.2.2.1", "4.2.2.2", "94.140.14.14", "94.140.15.15",
            "76.76.2.0", "76.76.10.0",
        )

        fun normalizeEngine(value: String?): String {
            val text = value?.trim()?.lowercase().orEmpty()
            return when {
                text in ENGINES -> text
                text == "masterdns" -> ENGINE_MASTER
                text == "stormdns" -> ENGINE_STORM
                text == "cottendns" -> ENGINE_COTTEN
                else -> ENGINE_MASTER
            }
        }

        fun normalizeDomains(text: String?): List<String> =
            text.orEmpty().split(Regex("[,;\\s]+"))
                .map { it.trim().trimEnd('.').lowercase() }
                .filter { it.isNotEmpty() }
                .distinct()

        fun parseResolvers(text: String?): List<String> =
            text.orEmpty().split(Regex("[,;\\s]+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .distinct()

        /** Lenient domain check: labels of letters/digits/hyphens separated by dots. */
        fun isValidDomainName(value: String): Boolean {
            val text = value.trim().trimEnd('.')
            if (text.isEmpty() || text.length > 253) return false
            if (!text.contains('.')) return false
            return text.split('.').all { label ->
                label.isNotEmpty() && label.length <= 63 &&
                    label.all { it.isLetterOrDigit() || it == '-' || it == '_' } &&
                    !label.startsWith('-') && !label.endsWith('-')
            }
        }

        /** Base64 Ed25519 key check used by the Soar form. */
        fun isValidSoarKey(value: String): Boolean {
            val raw = value.trim()
            if (raw.isEmpty()) return false
            return CatDnsProfile(engine = ENGINE_SOAR, domains = "a.example.com", encryptionKey = raw).soarPublicKeyOrNull() != null
        }

        private fun tomlString(value: String): String = buildString {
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
    }
}

package com.v2ray.ang.dto

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.v2ray.ang.core.DnsResolvers
import java.util.Locale

/**
 * CatNG: options of a DNS tunnel engine profile (MasterDNS, StormDNS, CottenDNS, Soar), stored as
 * JSON in [com.v2ray.ang.dto.entities.ProfileItem.dnsOptions].
 *
 * [domains] holds the tunnel domain(s); for Soar it is the single tunnel zone.
 * [encryptionKey] holds the shared encryption key of Master/Storm/Cotten and the base64 Ed25519
 * public key of Soar.
 */
data class DnsProfileOptions(
    val domains: String = "",
    val encryptionKey: String = "",
    val encryptionMethod: Int = 1,
    val resolvers: String = "",
    /** Id of a [com.v2ray.ang.core.ResolverList] whose entries are used as resolvers; takes precedence over [resolvers]. */
    val resolverListId: String = "",
    val cotten: CottenOptions = CottenOptions(),
    val soar: SoarOptions = SoarOptions(),
) {
    fun normalized(): DnsProfileOptions = copy(
        domains = normalizeDomains(domains).joinToString(", "),
        encryptionKey = encryptionKey.trim(),
        encryptionMethod = encryptionMethod.coerceIn(0, 5),
        resolvers = DnsResolvers.parse(resolvers).joinToString("\n"),
        resolverListId = resolverListId.trim(),
        cotten = cotten.normalized(),
        soar = soar.normalized(),
    )

    /**
     * Replaces the inline resolver text with the entries of [resolverListId] when a named resolver
     * list is selected, so validation, rendering and sharing all see the live list content.
     */
    fun withResolvedResolverList(): DnsProfileOptions {
        val id = resolverListId.trim()
        if (id.isEmpty()) return this
        val entries = com.v2ray.ang.core.ResolverListStore.resolvers(id) ?: return this
        val text = entries.joinToString("\n")
        return copy(
            resolvers = text,
            soar = soar.copy(resolvers = text),
        )
    }

    fun toJson(): String = toJsonObject().toString()

    fun toJsonObject(): JsonObject = JsonObject().apply {
        addProperty("domains", domains)
        addProperty("encryptionKey", encryptionKey)
        addProperty("encryptionMethod", encryptionMethod)
        addProperty("resolvers", resolvers)
        if (resolverListId.isNotBlank()) addProperty("resolverListId", resolverListId)
        add("cotten", cotten.toJsonObject())
        add("soar", soar.toJsonObject())
    }

    companion object {
        fun fromJson(text: String?, normalize: Boolean = true): DnsProfileOptions {
            val options = parseJson(text)
            return if (normalize) options.normalized() else options
        }

        private fun parseJson(text: String?): DnsProfileOptions {
            if (text.isNullOrBlank()) return DnsProfileOptions()
            val root = try {
                JsonParser.parseString(text).takeIf { it.isJsonObject }?.asJsonObject ?: return DnsProfileOptions()
            } catch (_: RuntimeException) {
                return DnsProfileOptions()
            }
            return DnsProfileOptions(
                domains = root.string("domains", ""),
                encryptionKey = root.string("encryptionKey", ""),
                encryptionMethod = root.int("encryptionMethod", 1),
                resolvers = root.string("resolvers", ""),
                resolverListId = root.string("resolverListId", ""),
                cotten = CottenOptions.fromJsonObject(root.obj("cotten")),
                soar = SoarOptions.fromJsonObject(root.obj("soar")),
            )
        }

        /** Splits comma/semicolon/space separated domain text into normalized domain names. */
        fun normalizeDomains(text: String?): List<String> =
            text.orEmpty().split(Regex("[,;\\s]+"))
                .map { it.trim().trimEnd('.').lowercase(Locale.ROOT) }
                .filter { it.isNotEmpty() }
                .distinct()
    }
}

data class CottenOptions(
    /** default / speed / survival / tcp-survival (upstream CONFIG_PRESET). */
    val configPreset: String = "default",
    /** legacy / cottenmax (upstream TUNNEL_MODE). */
    val tunnelMode: String = "legacy",
    /** preset (follow CONFIG_PRESET) or auto / udp / tcp / dot / doh / doh3 / doq. */
    val transport: String = "preset",
    /** auto / dual / ipv4 / ipv6 (RESOLVER_IP_MODE). */
    val ipMode: String = "auto",
    /** Empty follows the preset; otherwise comma separated query types (TXT, CNAME, HTTPS, A). */
    val queryTypes: String = "",
    /** 0 follows the preset; otherwise 16..63 (QNAME_LABEL_LENGTH). */
    val qnameLabelLength: Int = 0,
    val rateLimitEnabled: Boolean = true,
    /** Hard DNS query rate cap; 0 = off. Not supported in CottenMax mode. */
    val queryRateLimit: Int = 0,
    /** total / resolver / domain. */
    val queryRateScope: String = "total",
    val queryRateBurst: Int = 1,
    /** QUERY_TIMING_JITTER: 0.0 off, 0.15 light, 0.35 strong (0..1). */
    val timingJitter: Double = 0.0,
    /** MTU_BACKGROUND_PARALLELISM (1..100). */
    val backgroundScanParallelism: Int = 1,
    val resolverTlsServerName: String = "",
    val resolverTlsPin: String = "",
    val resolverDotPort: Int = 853,
    val resolverDohPort: Int = 443,
    val resolverDohPath: String = "/dns-query",
    val max: CottenMaxOptions = CottenMaxOptions(),
) {
    fun normalized(): CottenOptions = copy(
        configPreset = normalizePreset(configPreset),
        tunnelMode = if (tunnelMode.trim().lowercase(Locale.ROOT) == "cottenmax") "cottenmax" else "legacy",
        transport = transport.trim().lowercase(Locale.ROOT).takeIf { it in DnsOptionValues.cottenTransports } ?: "preset",
        ipMode = ipMode.trim().lowercase(Locale.ROOT).takeIf { it in DnsOptionValues.cottenIpModes } ?: "auto",
        queryTypes = normalizeQueryTypes(queryTypes),
        qnameLabelLength = if (qnameLabelLength in 16..63) qnameLabelLength else 0,
        queryRateLimit = queryRateLimit.coerceIn(0, 100_000),
        queryRateScope = queryRateScope.trim().lowercase(Locale.ROOT).takeIf { it in DnsOptionValues.rateScopes } ?: "total",
        queryRateBurst = queryRateBurst.coerceIn(1, 64),
        timingJitter = timingJitter.coerceIn(0.0, 1.0),
        backgroundScanParallelism = backgroundScanParallelism.coerceIn(1, 100),
        resolverTlsServerName = resolverTlsServerName.trim(),
        resolverTlsPin = resolverTlsPin.trim(),
        resolverDotPort = resolverDotPort.coerceIn(1, 65535),
        resolverDohPort = resolverDohPort.coerceIn(1, 65535),
        resolverDohPath = resolverDohPath.trim().let { if (it.isEmpty()) "/dns-query" else if (it.startsWith("/")) it else "/$it" },
        max = max.normalized(),
    )

    fun toJsonObject(): JsonObject = JsonObject().apply {
        addProperty("configPreset", configPreset)
        addProperty("tunnelMode", tunnelMode)
        addProperty("transport", transport)
        addProperty("ipMode", ipMode)
        addProperty("queryTypes", queryTypes)
        addProperty("qnameLabelLength", qnameLabelLength)
        addProperty("rateLimitEnabled", rateLimitEnabled)
        addProperty("queryRateLimit", queryRateLimit)
        addProperty("queryRateScope", queryRateScope)
        addProperty("queryRateBurst", queryRateBurst)
        addProperty("timingJitter", timingJitter)
        addProperty("backgroundScanParallelism", backgroundScanParallelism)
        addProperty("resolverTlsServerName", resolverTlsServerName)
        addProperty("resolverTlsPin", resolverTlsPin)
        addProperty("resolverDotPort", resolverDotPort)
        addProperty("resolverDohPort", resolverDohPort)
        addProperty("resolverDohPath", resolverDohPath)
        add("max", max.toJsonObject())
    }

    companion object {
        fun normalizePreset(value: String): String = when (value.trim().lowercase(Locale.ROOT)) {
            "speed" -> "speed"
            "survival" -> "survival"
            "tcp", "tcp-survival", "tcp_survival" -> "tcp-survival"
            else -> "default"
        }

        fun normalizeQueryTypes(value: String): String =
            value.split(Regex("[,;\\s]+"))
                .map { it.trim().uppercase(Locale.ROOT) }
                .filter { it in DnsOptionValues.queryTypeTokens }
                .distinct()
                .joinToString(",")

        fun fromJsonObject(root: JsonObject?): CottenOptions {
            if (root == null) return CottenOptions()
            val defaults = CottenOptions()
            return CottenOptions(
                configPreset = root.string("configPreset", defaults.configPreset),
                tunnelMode = root.string("tunnelMode", defaults.tunnelMode),
                transport = root.string("transport", defaults.transport),
                ipMode = root.string("ipMode", defaults.ipMode),
                queryTypes = root.string("queryTypes", defaults.queryTypes),
                qnameLabelLength = root.int("qnameLabelLength", defaults.qnameLabelLength),
                rateLimitEnabled = root.bool("rateLimitEnabled", defaults.rateLimitEnabled),
                queryRateLimit = root.int("queryRateLimit", defaults.queryRateLimit),
                queryRateScope = root.string("queryRateScope", defaults.queryRateScope),
                queryRateBurst = root.int("queryRateBurst", defaults.queryRateBurst),
                timingJitter = root.dbl("timingJitter", defaults.timingJitter),
                backgroundScanParallelism = root.int("backgroundScanParallelism", defaults.backgroundScanParallelism),
                resolverTlsServerName = root.string("resolverTlsServerName", defaults.resolverTlsServerName),
                resolverTlsPin = root.string("resolverTlsPin", defaults.resolverTlsPin),
                resolverDotPort = root.int("resolverDotPort", defaults.resolverDotPort),
                resolverDohPort = root.int("resolverDohPort", defaults.resolverDohPort),
                resolverDohPath = root.string("resolverDohPath", defaults.resolverDohPath),
                max = CottenMaxOptions.fromJsonObject(root.obj("max")),
            )
        }
    }
}

/**
 * CottenMax beta options (upstream COTTENMAX_* keys, standby domains and resolver discovery).
 */
data class CottenMaxOptions(
    val holdMs: Int = 500,
    val fecDownloadEnabled: Boolean = false,
    val fecDataShards: Int = 4,
    val fecParityShards: Int = 1,
    val failoverAfterMs: Int = 3000,
    val safeQName: Int = 101,
    val maxQName: Int = 253,
    val maxAnswer: Int = 1232,
    val maxPathWindow: Int = 256,
    val maxInflight: Int = 256,
    val qnameLossGuard: Boolean = false,
    val sessionIdleMs: Int = 90_000,
    val standbyDomains: String = "",
    val discoveryEnabled: Boolean = false,
    val discoveryCountry: String = "",
    val discoveryCandidates: String = "",
    val discoveryWant: Int = 16,
    val discoveryConcurrency: Int = 16,
    val discoveryPaceMs: Int = 20,
    val discoverySampleRanges: Int = 0,
    val discoveryNetworkId: String = "",
    val discoveryCacheEnabled: Boolean = false,
    val dnsPaddingBlockSize: Int = 0,
    val labelCountJitter: Boolean = false,
    val http3Fallback: Boolean = false,
) {
    fun normalized(): CottenMaxOptions {
        val safe = safeQName.coerceIn(64, 253)
        val country = discoveryCountry.trim().lowercase(Locale.ROOT).takeIf { it.matches(Regex("[a-z]{2}")) }.orEmpty()
        val padding = if (dnsPaddingBlockSize <= 0) 0 else dnsPaddingBlockSize.coerceIn(16, 4096)
        return copy(
            holdMs = (holdMs.coerceIn(0, 1500) / 100) * 100,
            fecDataShards = fecDataShards.coerceIn(2, 16),
            fecParityShards = fecParityShards.coerceIn(1, 4),
            failoverAfterMs = failoverAfterMs.coerceIn(100, 60_000),
            safeQName = safe,
            maxQName = maxQName.coerceIn(safe, 253),
            maxAnswer = maxAnswer.coerceIn(512, 1232),
            maxPathWindow = maxPathWindow.coerceIn(1, 1024),
            maxInflight = maxInflight.coerceIn(1, 4096),
            sessionIdleMs = sessionIdleMs.coerceIn(1000, 90_000),
            standbyDomains = DnsProfileOptions.normalizeDomains(standbyDomains).joinToString(", "),
            discoveryCountry = country,
            discoveryCandidates = DnsResolvers.parse(discoveryCandidates).joinToString(", "),
            discoveryWant = discoveryWant.coerceIn(1, 4096),
            discoveryConcurrency = discoveryConcurrency.coerceIn(1, 64),
            discoveryPaceMs = discoveryPaceMs.coerceIn(1, 60_000),
            discoverySampleRanges = discoverySampleRanges.coerceIn(0, 4096),
            discoveryNetworkId = discoveryNetworkId.trim().take(256),
            dnsPaddingBlockSize = padding,
        )
    }

    fun toJsonObject(): JsonObject = JsonObject().apply {
        addProperty("holdMs", holdMs)
        addProperty("fecDownloadEnabled", fecDownloadEnabled)
        addProperty("fecDataShards", fecDataShards)
        addProperty("fecParityShards", fecParityShards)
        addProperty("failoverAfterMs", failoverAfterMs)
        addProperty("safeQName", safeQName)
        addProperty("maxQName", maxQName)
        addProperty("maxAnswer", maxAnswer)
        addProperty("maxPathWindow", maxPathWindow)
        addProperty("maxInflight", maxInflight)
        addProperty("qnameLossGuard", qnameLossGuard)
        addProperty("sessionIdleMs", sessionIdleMs)
        addProperty("standbyDomains", standbyDomains)
        addProperty("discoveryEnabled", discoveryEnabled)
        addProperty("discoveryCountry", discoveryCountry)
        addProperty("discoveryCandidates", discoveryCandidates)
        addProperty("discoveryWant", discoveryWant)
        addProperty("discoveryConcurrency", discoveryConcurrency)
        addProperty("discoveryPaceMs", discoveryPaceMs)
        addProperty("discoverySampleRanges", discoverySampleRanges)
        addProperty("discoveryNetworkId", discoveryNetworkId)
        addProperty("discoveryCacheEnabled", discoveryCacheEnabled)
        addProperty("dnsPaddingBlockSize", dnsPaddingBlockSize)
        addProperty("labelCountJitter", labelCountJitter)
        addProperty("http3Fallback", http3Fallback)
    }

    companion object {
        fun fromJsonObject(root: JsonObject?): CottenMaxOptions {
            if (root == null) return CottenMaxOptions()
            val d = CottenMaxOptions()
            return CottenMaxOptions(
                holdMs = root.int("holdMs", d.holdMs),
                fecDownloadEnabled = root.bool("fecDownloadEnabled", d.fecDownloadEnabled),
                fecDataShards = root.int("fecDataShards", d.fecDataShards),
                fecParityShards = root.int("fecParityShards", d.fecParityShards),
                failoverAfterMs = root.int("failoverAfterMs", d.failoverAfterMs),
                safeQName = root.int("safeQName", d.safeQName),
                maxQName = root.int("maxQName", d.maxQName),
                maxAnswer = root.int("maxAnswer", d.maxAnswer),
                maxPathWindow = root.int("maxPathWindow", d.maxPathWindow),
                maxInflight = root.int("maxInflight", d.maxInflight),
                qnameLossGuard = root.bool("qnameLossGuard", d.qnameLossGuard),
                sessionIdleMs = root.int("sessionIdleMs", d.sessionIdleMs),
                standbyDomains = root.string("standbyDomains", d.standbyDomains),
                discoveryEnabled = root.bool("discoveryEnabled", d.discoveryEnabled),
                discoveryCountry = root.string("discoveryCountry", d.discoveryCountry),
                discoveryCandidates = root.string("discoveryCandidates", d.discoveryCandidates),
                discoveryWant = root.int("discoveryWant", d.discoveryWant),
                discoveryConcurrency = root.int("discoveryConcurrency", d.discoveryConcurrency),
                discoveryPaceMs = root.int("discoveryPaceMs", d.discoveryPaceMs),
                discoverySampleRanges = root.int("discoverySampleRanges", d.discoverySampleRanges),
                discoveryNetworkId = root.string("discoveryNetworkId", d.discoveryNetworkId),
                discoveryCacheEnabled = root.bool("discoveryCacheEnabled", d.discoveryCacheEnabled),
                dnsPaddingBlockSize = root.int("dnsPaddingBlockSize", d.dnsPaddingBlockSize),
                labelCountJitter = root.bool("labelCountJitter", d.labelCountJitter),
                http3Fallback = root.bool("http3Fallback", d.http3Fallback),
            )
        }
    }
}

/**
 * Soar options passed to CatNG's `soar-client` wrapper (or the bundled Soar client library).
 */
data class SoarOptions(
    /** auto / on / only / off (TCP/53 transport). */
    val transport: String = "auto",
    val discovery: Boolean = true,
    val country: String = "IR",
    val discoveryWant: Int = 2,
    val discoveryConcurrency: Int = 2,
    val discoveryPaceMs: Int = 1000,
    val discoveryCandidates: String = "",
    val discoverySampleRanges: Int = 0,
    val discoveryCache: Boolean = true,
    /** Optional explicit resolvers, host[:port] per entry. */
    val resolvers: String = "",
    val safeQName: Int = 101,
    val maxQName: Int = 253,
    val maxAnswer: Int = 1232,
    val holdMs: Int = 500,
    val maxInflight: Int = 128,
    val maxPathWindow: Int = 32,
    val maxStreams: Int = 128,
    val streamWindowKiB: Int = 256,
    val sendBufferKiB: Int = 64,
    val sessionIdleSeconds: Int = 90,
    val dialTimeoutSeconds: Int = 90,
) {
    fun normalized(): SoarOptions {
        val safe = safeQName.coerceIn(101, 253)
        return copy(
            transport = transport.trim().lowercase(Locale.ROOT).takeIf { it in DnsOptionValues.soarTransports } ?: "auto",
            country = country.trim().uppercase(Locale.ROOT).takeIf { it.matches(Regex("[A-Z]{2}")) }.orEmpty(),
            discoveryWant = discoveryWant.coerceIn(1, 32),
            discoveryConcurrency = discoveryConcurrency.coerceIn(1, 16),
            discoveryPaceMs = discoveryPaceMs.coerceIn(100, 5000),
            discoveryCandidates = DnsResolvers.parse(discoveryCandidates).joinToString(", "),
            discoverySampleRanges = discoverySampleRanges.coerceIn(0, 4096),
            resolvers = DnsResolvers.parse(resolvers).joinToString("\n"),
            safeQName = safe,
            maxQName = maxQName.coerceIn(safe, 253),
            maxAnswer = maxAnswer.coerceIn(512, 1232),
            holdMs = holdMs.coerceIn(100, 1500),
            maxInflight = maxInflight.coerceIn(8, 1024),
            maxPathWindow = maxPathWindow.coerceIn(2, 128),
            maxStreams = maxStreams.coerceIn(8, 256),
            streamWindowKiB = streamWindowKiB.coerceIn(64, 1024),
            sendBufferKiB = sendBufferKiB.coerceIn(32, 1024),
            sessionIdleSeconds = sessionIdleSeconds.coerceIn(15, 110),
            dialTimeoutSeconds = dialTimeoutSeconds.coerceIn(5, 120),
        )
    }

    fun toJsonObject(): JsonObject = JsonObject().apply {
        addProperty("transport", transport)
        addProperty("discovery", discovery)
        addProperty("country", country)
        addProperty("discoveryWant", discoveryWant)
        addProperty("discoveryConcurrency", discoveryConcurrency)
        addProperty("discoveryPaceMs", discoveryPaceMs)
        addProperty("discoveryCandidates", discoveryCandidates)
        addProperty("discoverySampleRanges", discoverySampleRanges)
        addProperty("discoveryCache", discoveryCache)
        addProperty("resolvers", resolvers)
        addProperty("safeQName", safeQName)
        addProperty("maxQName", maxQName)
        addProperty("maxAnswer", maxAnswer)
        addProperty("holdMs", holdMs)
        addProperty("maxInflight", maxInflight)
        addProperty("maxPathWindow", maxPathWindow)
        addProperty("maxStreams", maxStreams)
        addProperty("streamWindowKiB", streamWindowKiB)
        addProperty("sendBufferKiB", sendBufferKiB)
        addProperty("sessionIdleSeconds", sessionIdleSeconds)
        addProperty("dialTimeoutSeconds", dialTimeoutSeconds)
    }

    companion object {
        fun fromJsonObject(root: JsonObject?): SoarOptions {
            if (root == null) return SoarOptions()
            val d = SoarOptions()
            return SoarOptions(
                transport = root.string("transport", d.transport),
                discovery = root.bool("discovery", d.discovery),
                country = root.string("country", d.country),
                discoveryWant = root.int("discoveryWant", d.discoveryWant),
                discoveryConcurrency = root.int("discoveryConcurrency", d.discoveryConcurrency),
                discoveryPaceMs = root.int("discoveryPaceMs", d.discoveryPaceMs),
                discoveryCandidates = root.string("discoveryCandidates", d.discoveryCandidates),
                discoverySampleRanges = root.int("discoverySampleRanges", d.discoverySampleRanges),
                discoveryCache = root.bool("discoveryCache", d.discoveryCache),
                resolvers = root.string("resolvers", d.resolvers),
                safeQName = root.int("safeQName", d.safeQName),
                maxQName = root.int("maxQName", d.maxQName),
                maxAnswer = root.int("maxAnswer", d.maxAnswer),
                holdMs = root.int("holdMs", d.holdMs),
                maxInflight = root.int("maxInflight", d.maxInflight),
                maxPathWindow = root.int("maxPathWindow", d.maxPathWindow),
                maxStreams = root.int("maxStreams", d.maxStreams),
                streamWindowKiB = root.int("streamWindowKiB", d.streamWindowKiB),
                sendBufferKiB = root.int("sendBufferKiB", d.sendBufferKiB),
                sessionIdleSeconds = root.int("sessionIdleSeconds", d.sessionIdleSeconds),
                dialTimeoutSeconds = root.int("dialTimeoutSeconds", d.dialTimeoutSeconds),
            )
        }
    }
}

/** Allowed values and default resolvers used by the forms, renderer and validator. */
object DnsOptionValues {
    val encryptionMethods = listOf(0, 1, 2, 3, 4, 5)
    val encryptionMethodLabels = listOf("None", "XOR", "ChaCha20", "AES-128-GCM", "AES-192-GCM", "AES-256-GCM")
    val configPresets = listOf("default", "speed", "survival", "tcp-survival")
    val tunnelModes = listOf("legacy", "cottenmax")
    val cottenTransports = listOf("preset", "auto", "udp", "tcp", "dot", "doh", "doh3", "doq")
    val cottenIpModes = listOf("auto", "dual", "ipv4", "ipv6")
    val encryptedTransports = setOf("dot", "doh", "doh3", "doq")
    val queryTypeChoices = listOf("", "TXT", "TXT,HTTPS", "TXT,CNAME,HTTPS,A")
    val queryTypeTokens = setOf("TXT", "CNAME", "HTTPS", "A")
    val rateLimitChoices = listOf(0, 2, 3, 5, 8, 10)
    val rateScopes = listOf("total", "resolver", "domain")
    val soarTransports = listOf("auto", "on", "only", "off")

    /** Well-known public resolvers used when a profile leaves the resolver list blank. */
    val defaultResolvers: List<String> = listOf(
        "8.8.8.8",
        "8.8.4.4",
        "1.1.1.1",
        "1.0.0.1",
        "9.9.9.9",
        "149.112.112.112",
        "208.67.222.222",
        "208.67.220.220",
        "4.2.2.1",
        "4.2.2.2",
        "94.140.14.14",
        "94.140.15.15",
        "76.76.2.0",
        "76.76.10.0",
    )
}

private fun JsonObject.primitive(name: String) =
    get(name)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive

private fun JsonObject.string(name: String, default: String): String =
    runCatching { primitive(name)?.asString }.getOrNull() ?: default

private fun JsonObject.int(name: String, default: Int): Int =
    runCatching { primitive(name)?.asInt }.getOrNull() ?: default

private fun JsonObject.dbl(name: String, default: Double): Double =
    runCatching { primitive(name)?.asDouble }.getOrNull() ?: default

private fun JsonObject.bool(name: String, default: Boolean): Boolean =
    runCatching { primitive(name)?.asBoolean }.getOrNull() ?: default

private fun JsonObject.obj(name: String): JsonObject? =
    get(name)?.takeIf { it.isJsonObject }?.asJsonObject

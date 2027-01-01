package com.v2ray.ang.fmt

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.v2ray.ang.core.DnsProfileValidator
import com.v2ray.ang.core.DnsPublicKey
import com.v2ray.ang.core.DnsResolvers
import com.v2ray.ang.core.ResolverListStore
import com.v2ray.ang.dto.CottenMaxOptions
import com.v2ray.ang.dto.CottenOptions
import com.v2ray.ang.dto.DnsOptionValues
import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.dto.SoarOptions
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.DnsEngine
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.util.Utils
import java.net.URI
import java.util.Base64
import java.util.Locale

/**
 * Share links for the DNS tunnel engines.
 *
 * Clipboard/QR imports first accept WhiteDNS's official profile links
 * (`masterdns://`, `stormdns://`, `cottendns://`, `soar://` followed by a base64url JSON payload
 * with `schema: "whitedns.profile"`, version 1) and map their profile/server/engine settings into
 * CatNG's [DnsProfileOptions]. CatNG's own compact links are still accepted as a fallback:
 *
 * ```
 * masterdns://<domain>?key=<encryption-key>&method=<0..5>[&domains=a,b][&resolvers=r1,r2]#<name>
 * stormdns://...   (same)
 * cottendns://...  (&options=<base64url JSON of CottenOptions>)
 * soar://<zone>?pubkey=<base64 Ed25519>&options=<base64url JSON of SoarOptions>#<name>
 * ```
 */
object DnsProfileFmt : FmtBase() {

    fun parse(str: String): ProfileItem? {
        val text = str.trim()
        parseWhiteDnsProfile(text)?.let { return it }
        val uri = try {
            URI(Utils.fixIllegalUrl(text))
        } catch (_: Exception) {
            return null
        }
        val engine = DnsEngine.fromScheme(uri.scheme) ?: return null
        val query = if (uri.rawQuery.isNullOrEmpty()) emptyMap() else getQueryParam(uri)
        val host = uri.host?.trim()?.trimEnd('.').orEmpty()
            .ifEmpty { uri.authority?.substringBefore('@')?.substringBefore(':')?.trim()?.trimEnd('.').orEmpty() }
        val domains = query["domains"]?.takeIf { it.isNotBlank() } ?: host
        val remarks = Utils.decodeURIComponent(uri.rawFragment.orEmpty()).trim()

        val encodedOptions = query["options"]?.takeIf { it.isNotBlank() }
        val decodedOptions = encodedOptions?.let { decodeOptions(it) }
        if (encodedOptions != null && decodedOptions == null) return null
        var options: DnsProfileOptions
        if (engine == DnsEngine.SOAR) {
            val soar = decodedOptions?.takeIf { it.isJsonObject }?.asJsonObject?.let { SoarOptions.fromJsonObject(it) }
                ?: SoarOptions()
            options = DnsProfileOptions(
                domains = domains,
                encryptionKey = query["pubkey"] ?: query["key"].orEmpty(),
                soar = soar,
            )
        } else {
            val cotten = if (engine == DnsEngine.COTTEN) {
                decodedOptions?.takeIf { it.isJsonObject }?.asJsonObject?.let { CottenOptions.fromJsonObject(it) }
                    ?: CottenOptions()
            } else CottenOptions()
            val method = query["method"]?.toIntOrNull() ?: 1
            val resolvers = DnsResolvers.parse(query["resolvers"]).joinToString("\n")
            options = DnsProfileOptions(
                domains = domains,
                encryptionKey = query["key"].orEmpty(),
                encryptionMethod = method,
                resolvers = resolvers,
                cotten = cotten,
            )
        }
        val name = remarks.ifBlank { null }
        // Required fields and every engine option are validated on the raw options; a link whose
        // settings would be refused by the engine is not imported.
        if (DnsProfileValidator.validate(engine, name ?: "profile", options).isNotEmpty()) return null
        if (engine == DnsEngine.SOAR && DnsPublicKey.normalize(options.encryptionKey) == null) return null
        val config = ProfileItem.create(engine.configType)
        val normalizedDomains = DnsProfileOptions.normalizeDomains(options.domains)
        config.remarks = name ?: normalizedDomains.firstOrNull().orEmpty()
        config.server = normalizedDomains.firstOrNull()
        config.serverPort = null
        config.dnsOptions = options.normalized().toJson()
        return config
    }

    fun toUri(config: ProfileItem): String {
        val engine = DnsEngine.fromConfigType(config.configType) ?: return ""
        val options = DnsProfileOptions.fromJson(config.dnsOptions).withResolvedResolverList()
        val domains = DnsProfileOptions.normalizeDomains(options.domains)
            .ifEmpty { listOfNotNull(config.server?.trim()?.trimEnd('.')?.lowercase()).filter { it.isNotEmpty() } }
        val primary = domains.firstOrNull().orEmpty()
        val query = linkedMapOf<String, String>()
        if (engine == DnsEngine.SOAR) {
            query["pubkey"] = options.encryptionKey.trim()
            query["options"] = encodeOptions(options.soar.toJsonObject().toString())
        } else {
            query["key"] = options.encryptionKey.trim()
            query["method"] = options.encryptionMethod.toString()
            if (domains.size > 1) query["domains"] = domains.joinToString(",")
            DnsResolvers.parse(options.resolvers).takeIf { it.isNotEmpty() }?.let { query["resolvers"] = it.joinToString(",") }
            if (engine == DnsEngine.COTTEN) query["options"] = encodeOptions(options.cotten.toJsonObject().toString())
        }
        val queryText = query.entries.joinToString("&") { "${it.key}=${Utils.encodeURIComponent(it.value)}" }
        return "$primary?$queryText#${Utils.encodeURIComponent(config.remarks)}"
    }

    /**
     * Official WhiteDNS profile link: `<scheme>://<base64url(JSON)>`, schema `whitedns.profile`
     * version 1. Returns null when the link is not that format, so CatNG's own links still parse.
     */
    private fun parseWhiteDnsProfile(text: String): ProfileItem? {
        val lower = text.lowercase(Locale.ROOT)
        val engine = when {
            lower.startsWith("masterdns://") -> DnsEngine.MASTER
            lower.startsWith("stormdns://") -> DnsEngine.STORM
            lower.startsWith("cottendns://") -> DnsEngine.COTTEN
            lower.startsWith("soar://") -> DnsEngine.SOAR
            else -> return null
        }
        val payload = text.substringAfter("://").trim().substringBefore('#').substringBefore('?')
        if (payload.isEmpty() || !payload.matches(Regex("[A-Za-z0-9_=-]+"))) return null
        val root = decodeOptions(payload)?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        if (root.str("schema") != "whitedns.profile") return null
        if (root.optInt("version", 0) != 1) return null
        val profile = root.obj("profile") ?: return null
        val server = profile.obj("server") ?: return null
        val domain = server.str("domain", "").trim().trimEnd('.')
        if (domain.isEmpty()) return null
        val name = profile.str("name", "").trim().ifBlank { null }

        val options: DnsProfileOptions
        if (engine == DnsEngine.SOAR) {
            val key = server.str("public_key", "").trim()
            if (key.isEmpty()) return null
            // WhiteDNS falls back to 1.1.1.1 when a Soar link carries no resolver array.
            val resolvers = if (profile.has("resolvers")) {
                val element = profile.get("resolvers")
                if (element == null || !element.isJsonArray) return null
                strings(element).ifEmpty { return null }
            } else {
                listOf("1.1.1.1")
            }
            if (resolvers.size > 8192 || resolvers.any { '/' in it }) return null
            val settings = profile.obj("soarSettings")
            val d = SoarOptions()
            val soar = SoarOptions(
                transport = settings?.str("transport", d.transport) ?: d.transport,
                discovery = settings?.optBool("discovery", d.discovery) ?: d.discovery,
                country = settings?.str("country", d.country) ?: d.country,
                discoveryWant = settings?.optInt("discoveryWant", d.discoveryWant) ?: d.discoveryWant,
                discoveryConcurrency = settings?.optInt("discoveryConcurrency", d.discoveryConcurrency)
                    ?: d.discoveryConcurrency,
                discoveryPaceMs = settings?.optInt("discoveryPaceMs", d.discoveryPaceMs) ?: d.discoveryPaceMs,
                discoveryCandidates = settings?.str("discoveryCandidates", d.discoveryCandidates)
                    ?: d.discoveryCandidates,
                discoverySampleRanges = settings?.optInt("discoverySampleRanges", d.discoverySampleRanges)
                    ?: d.discoverySampleRanges,
                discoveryCache = settings?.optBool("discoveryCache", d.discoveryCache) ?: d.discoveryCache,
                resolvers = resolvers.joinToString("\n"),
                safeQName = settings?.optInt("safeQName", d.safeQName) ?: d.safeQName,
                maxQName = settings?.optInt("maxQName", d.maxQName) ?: d.maxQName,
                maxAnswer = settings?.optInt("maxAnswer", d.maxAnswer) ?: d.maxAnswer,
                holdMs = settings?.optInt("holdMs", d.holdMs) ?: d.holdMs,
                maxInflight = settings?.optInt("maxInflight", d.maxInflight) ?: d.maxInflight,
                maxPathWindow = settings?.optInt("maxPathWindow", d.maxPathWindow) ?: d.maxPathWindow,
                maxStreams = settings?.optInt("maxStreams", d.maxStreams) ?: d.maxStreams,
                streamWindowKiB = settings?.optInt("streamWindowKiB", d.streamWindowKiB) ?: d.streamWindowKiB,
                sendBufferKiB = settings?.optInt("sendBufferKiB", d.sendBufferKiB) ?: d.sendBufferKiB,
                sessionIdleSeconds = settings?.optInt("sessionIdleSeconds", d.sessionIdleSeconds)
                    ?: d.sessionIdleSeconds,
                dialTimeoutSeconds = settings?.optInt("dialTimeoutSeconds", d.dialTimeoutSeconds)
                    ?: d.dialTimeoutSeconds,
            )
            options = DnsProfileOptions(
                domains = domain,
                encryptionKey = key,
                resolvers = "",
                soar = soar,
            )
        } else {
            val key = server.str("encryption_key", "").trim()
            if (key.isEmpty()) return null
            val method = server.optInt("encryption_method", 1).coerceIn(0, 5)
            // StormDNS/CottenDNS links do not carry resolvers; select CatNG's built-in default list
            // list for them, so point the imported profile at CatNG's built-in copy of that list.
            options = DnsProfileOptions(
                domains = domain,
                encryptionKey = key,
                encryptionMethod = method,
                resolvers = "",
                resolverListId = ResolverListStore.DEFAULT_ID,
                cotten = if (engine == DnsEngine.COTTEN) whiteDnsCotten(profile) else CottenOptions(),
            )
        }

        if (DnsProfileValidator.validate(engine, name ?: "profile", options).isNotEmpty()) return null
        if (engine == DnsEngine.SOAR && DnsPublicKey.normalize(options.encryptionKey) == null) return null
        val normalizedDomains = DnsProfileOptions.normalizeDomains(options.domains)
        val config = ProfileItem.create(engine.configType)
        config.remarks = name ?: normalizedDomains.firstOrNull().orEmpty()
        config.server = normalizedDomains.firstOrNull()
        config.serverPort = null
        config.dnsOptions = options.normalized().toJson()
        return config
    }

    /** Maps WhiteDNS's `cottenSettings` payload into CatNG's [CottenOptions]. */
    private fun whiteDnsCotten(profile: JsonObject): CottenOptions {
        val settings = profile.obj("cottenSettings") ?: profile
        val presetRaw = settings.str("configPreset", "default").trim().lowercase(Locale.ROOT)
        val compatibility = presetRaw == "master-storm"
        val preset = when (presetRaw) {
            "speed" -> "speed"
            "survival" -> "survival"
            "tcp", "tcp-survival", "tcp_survival" -> "tcp-survival"
            else -> "default"
        }
        val tunnelMode = if (compatibility) "legacy" else when (settings.str("tunnelMode", "legacy").trim().lowercase(Locale.ROOT)) {
            "cottenmax" -> "cottenmax"
            else -> "legacy"
        }
        val transport = if (compatibility) {
            "udp"
        } else {
            val raw = settings.str("transportMode", "preset").trim().lowercase(Locale.ROOT)
            if (raw in DnsOptionValues.cottenTransports) raw else "preset"
        }
        val ipMode = if (compatibility) {
            "auto"
        } else {
            val raw = settings.str("ipMode", "preset").trim().lowercase(Locale.ROOT)
            if (raw in DnsOptionValues.cottenIpModes) raw else "auto"
        }
        val qnameLabelLength = if (compatibility) 63 else when (settings.str("qnameMode", "preset").trim().lowercase(Locale.ROOT)) {
            "off" -> 63
            "moderate" -> 42
            "aggressive" -> 32
            else -> 0
        }
        val queryTypes = if (compatibility) {
            "TXT"
        } else when (settings.str("deliveryMode", "preset").trim().lowercase(Locale.ROOT)) {
            "txt" -> "TXT"
            "txt-cname" -> "TXT,CNAME"
            "txt-https" -> "TXT,HTTPS"
            // CatNG's query type choices have TXT, CNAME, HTTPS and A; AAAA-only modes keep TXT.
            "txt-aaaa" -> "TXT"
            "all" -> "TXT,CNAME,HTTPS,A"
            else -> ""
        }
        val rate = settings.str("queryRateLimit", "off").trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val rateScope = settings.str("queryRateScope", "total").trim().lowercase(Locale.ROOT)
            .takeIf { it in DnsOptionValues.rateScopes } ?: "total"
        val jitter = when (settings.str("timingMask", "off").trim().lowercase(Locale.ROOT)) {
            "light" -> 0.3
            "strong" -> 0.6
            else -> 0.0
        }
        val max = settings.obj("cottenMaxOptions") ?: profile.obj("cottenMaxOptions")
        val d = CottenMaxOptions()
        val maxOptions = CottenMaxOptions(
            holdMs = max?.optInt("holdMs", d.holdMs) ?: d.holdMs,
            fecDownloadEnabled = max?.optBool("fecDownloadEnabled", d.fecDownloadEnabled) ?: d.fecDownloadEnabled,
            fecDataShards = max?.optInt("fecDataShards", d.fecDataShards) ?: d.fecDataShards,
            fecParityShards = max?.optInt("fecParityShards", d.fecParityShards) ?: d.fecParityShards,
            failoverAfterMs = max?.optInt("failoverAfterMs", d.failoverAfterMs) ?: d.failoverAfterMs,
            safeQName = max?.optInt("safeQName", d.safeQName) ?: d.safeQName,
            maxQName = max?.optInt("maxQName", d.maxQName) ?: d.maxQName,
            maxAnswer = max?.optInt("maxAnswer", d.maxAnswer) ?: d.maxAnswer,
            maxPathWindow = max?.optInt("maxPathWindow", d.maxPathWindow) ?: d.maxPathWindow,
            maxInflight = max?.optInt("maxInflight", d.maxInflight) ?: d.maxInflight,
            qnameLossGuard = max?.optBool("qnameLossGuard", d.qnameLossGuard) ?: d.qnameLossGuard,
            sessionIdleMs = max?.optInt("sessionIdleMs", d.sessionIdleMs) ?: d.sessionIdleMs,
            standbyDomains = max?.str("standbyDomains", d.standbyDomains) ?: d.standbyDomains,
            discoveryEnabled = max?.optBool("discoveryEnabled", d.discoveryEnabled) ?: d.discoveryEnabled,
            discoveryCountry = max?.str("discoveryCountry", d.discoveryCountry) ?: d.discoveryCountry,
            discoveryCandidates = max?.str("discoveryCandidates", d.discoveryCandidates) ?: d.discoveryCandidates,
            discoveryWant = max?.optInt("discoveryWant", d.discoveryWant) ?: d.discoveryWant,
            discoveryConcurrency = max?.optInt("discoveryConcurrency", d.discoveryConcurrency) ?: d.discoveryConcurrency,
            discoveryPaceMs = max?.optInt("discoveryPaceMs", d.discoveryPaceMs) ?: d.discoveryPaceMs,
            discoverySampleRanges = max?.optInt("discoverySampleRanges", d.discoverySampleRanges)
                ?: d.discoverySampleRanges,
            discoveryNetworkId = max?.str("discoveryNetworkId", d.discoveryNetworkId) ?: d.discoveryNetworkId,
            discoveryCacheEnabled = max?.optBool("discoveryCacheEnabled", d.discoveryCacheEnabled)
                ?: d.discoveryCacheEnabled,
            dnsPaddingBlockSize = max?.optInt("dnsPaddingBlockSize", d.dnsPaddingBlockSize) ?: d.dnsPaddingBlockSize,
            labelCountJitter = max?.optBool("labelCountJitter", d.labelCountJitter) ?: d.labelCountJitter,
            http3Fallback = max?.optBool("doh3FallbackToDoh", d.http3Fallback) ?: d.http3Fallback,
        )
        return CottenOptions(
            configPreset = preset,
            tunnelMode = tunnelMode,
            transport = transport,
            ipMode = ipMode,
            queryTypes = queryTypes,
            qnameLabelLength = qnameLabelLength,
            rateLimitEnabled = true,
            queryRateLimit = rate,
            queryRateScope = rateScope,
            queryRateBurst = 1,
            timingJitter = jitter,
            backgroundScanParallelism = settings.optInt("backgroundScanParallelism", 1).coerceIn(1, 100),
            resolverTlsServerName = settings.str("resolverTlsServerName", ""),
            resolverTlsPin = settings.str("resolverTlsPin", ""),
            resolverDotPort = settings.str("resolverDoTPort", "853").toIntOrNull()?.takeIf { it in 1..65535 } ?: 853,
            resolverDohPort = settings.str("resolverDoHPort", "443").toIntOrNull()?.takeIf { it in 1..65535 } ?: 443,
            resolverDohPath = settings.str("resolverDohPath", "/dns-query").ifBlank { "/dns-query" },
            max = maxOptions,
        )
    }

    private fun strings(element: com.google.gson.JsonElement?): List<String> {
        if (element == null || !element.isJsonArray) return emptyList()
        return element.asJsonArray.mapNotNull { item ->
            item.takeIf { it.isJsonPrimitive }?.asJsonPrimitive?.takeIf { it.isString }?.asString
        }.filter { it.isNotBlank() }
    }

    private fun com.google.gson.JsonObject.obj(name: String): com.google.gson.JsonObject? =
        get(name)?.takeIf { it.isJsonObject }?.asJsonObject

    private fun com.google.gson.JsonObject.str(name: String, default: String = ""): String =
        get(name)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString ?: default

    private fun com.google.gson.JsonObject.optInt(name: String, default: Int): Int =
        runCatching {
            get(name)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asInt
        }.getOrNull() ?: default

    private fun com.google.gson.JsonObject.optBool(name: String, default: Boolean): Boolean =
        runCatching {
            get(name)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean
        }.getOrNull() ?: default

    private fun encodeOptions(json: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(json.toByteArray(Charsets.UTF_8))

    private fun decodeOptions(value: String): com.google.gson.JsonElement? {
        return try {
            val padded = value + "=".repeat((4 - value.length % 4) % 4)
            val json = String(Base64.getUrlDecoder().decode(padded), Charsets.UTF_8)
            JsonParser.parseString(json)
        } catch (_: RuntimeException) {
            null
        }
    }

}

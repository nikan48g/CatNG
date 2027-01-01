@file:OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)

package dev.cluvex.zedsecure.domain.config

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Share links of CatNG's DNS tunnel engines.
 *
 * Accepts both the compact CatNG form and WhiteDNS's official profile payload:
 * ```
 * masterdns://<domain>?key=<key>&method=<0..5>[&domains=a,b][&resolvers=r1,r2]#<name>
 * stormdns://...   cottendns://...   soar://<zone>?pubkey=<base64 Ed25519>&options=<base64url JSON>
 * masterdns://<base64url(JSON with schema "whitedns.profile" version 1)>
 * ```
 */
object CatDnsLink {
    private val SCHEMES = mapOf(
        "masterdns" to CatDnsProfile.ENGINE_MASTER,
        "stormdns" to CatDnsProfile.ENGINE_STORM,
        "cottendns" to CatDnsProfile.ENGINE_COTTEN,
        "soar" to CatDnsProfile.ENGINE_SOAR,
    )

    private fun schemeOf(link: String): Pair<String, String>? {
        val trimmed = link.trim()
        val index = trimmed.indexOf("://")
        if (index <= 0) return null
        val scheme = trimmed.substring(0, index).lowercase()
        return SCHEMES[scheme]?.let { it to trimmed.substring(index + 3) }
    }

    fun handles(link: String): Boolean = schemeOf(link) != null

    fun parse(link: String): Pair<String, CatDnsProfile>? {
        val (engine, body) = schemeOf(link) ?: return null
        parseWhiteDnsProfile(engine, body)?.let { return it }
        val fragment = body.substringAfter('#', "")
        val withoutFragment = body.substringBefore('#')
        val query = withoutFragment.substringAfter('?', "")
        val authority = withoutFragment.substringBefore('?')
        val host = authority.substringAfterLast('@').substringBefore(':').trim().trimEnd('.').lowercase()
        val params = parseQuery(query)
        val name = decode(fragment).trim().ifBlank { host }

        val domains = params["domains"]?.takeIf { it.isNotBlank() } ?: host
        val optionsJson = params["options"]?.takeIf { it.isNotBlank() }?.let { decodeBase64(decode(it)) }
        val optionsObj = optionsJson?.let { runCatching { Json.parseToJsonElement(it).jsonObject }.getOrNull() }
        if (engine == CatDnsProfile.ENGINE_SOAR) {
            val key = params["pubkey"] ?: params["key"].orEmpty()
            val profile = CatDnsProfile(
                engine = engine,
                domains = domains,
                encryptionKey = key.trim(),
                resolvers = resolverText(optionsObj),
                soarTransport = optionsObj.str("transport") ?: "auto",
                soarDiscovery = optionsObj.bool("discovery") ?: true,
                soarCountry = optionsObj.str("country") ?: "IR",
            ).normalized()
            if (profile.problem != null) return null
            return name to profile
        }
        val method = params["method"]?.toIntOrNull() ?: 1
        val profile = CatDnsProfile(
            engine = engine,
            domains = domains,
            encryptionKey = params["key"].orEmpty().trim(),
            encryptionMethod = method,
            resolvers = resolverText(optionsObj).ifBlank { params["resolvers"]?.let { decode(it) }.orEmpty() },
            cottenPreset = optionsObj.str("configPreset") ?: "default",
            cottenTunnelMode = optionsObj.str("tunnelMode") ?: "legacy",
            cottenTransport = optionsObj.str("transport") ?: "preset",
            cottenIpMode = optionsObj.str("ipMode") ?: "auto",
        ).normalized()
        if (profile.problem != null) return null
        return name to profile
    }

    fun build(name: String, profile: CatDnsProfile): String {
        val normalized = profile.normalized()
        val scheme = when (normalized.engineId) {
            CatDnsProfile.ENGINE_STORM -> "stormdns"
            CatDnsProfile.ENGINE_COTTEN -> "cottendns"
            CatDnsProfile.ENGINE_SOAR -> "soar"
            else -> "masterdns"
        }
        val domains = normalized.domainList
        val primary = domains.firstOrNull().orEmpty()
        val query = mutableListOf<Pair<String, String>>()
        if (normalized.engineId == CatDnsProfile.ENGINE_SOAR) {
            val options = JsonObject(mapOf(
                "transport" to JsonPrimitive(normalized.soarTransport),
                "discovery" to JsonPrimitive(normalized.soarDiscovery),
                "country" to JsonPrimitive(normalized.soarCountry),
                "resolvers" to JsonArray(normalized.resolverList.map { JsonPrimitive(it) }),
            ))
            query += "pubkey" to normalized.encryptionKey
            query += "options" to encodeBase64(options.toString())
        } else {
            query += "key" to normalized.encryptionKey
            query += "method" to normalized.encryptionMethod.toString()
            if (domains.size > 1) query += "domains" to domains.joinToString(",")
            if (normalized.resolverList.isNotEmpty()) query += "resolvers" to normalized.resolverList.joinToString(",")
            if (normalized.engineId == CatDnsProfile.ENGINE_COTTEN) {
                val options = JsonObject(mapOf(
                    "configPreset" to JsonPrimitive(normalized.cottenPreset),
                    "tunnelMode" to JsonPrimitive(normalized.cottenTunnelMode),
                    "transport" to JsonPrimitive(normalized.cottenTransport),
                    "ipMode" to JsonPrimitive(normalized.cottenIpMode),
                ))
                query += "options" to encodeBase64(options.toString())
            }
        }
        val queryText = query.joinToString("&") { "${encode(it.first)}=${encode(it.second)}" }
        return "$scheme://$primary?$queryText#${encode(name)}"
    }

    private fun parseWhiteDnsProfile(engine: String, body: String): Pair<String, CatDnsProfile>? {
        val payload = body.substringBefore('#').substringBefore('?').trim()
        if (payload.isEmpty() || !payload.matches(Regex("[A-Za-z0-9_=-]+"))) return null
        val text = decodeBase64(payload) ?: return null
        val root = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return null
        if (root.str("schema") != "whitedns.profile" || root.int("version") != 1) return null
        val profile = root.obj("profile") ?: return null
        val server = profile.obj("server") ?: return null
        val domain = server.str("domain")?.trim()?.trimEnd('.') ?: return null
        if (domain.isEmpty()) return null
        val name = profile.str("name")?.trim()?.ifBlank { null } ?: domain
        if (engine == CatDnsProfile.ENGINE_SOAR) {
            val key = server.str("public_key")?.trim().orEmpty()
            if (key.isEmpty()) return null
            val resolvers = profile["resolvers"] as? JsonArray
            val list = resolvers?.mapNotNull { (it as? JsonPrimitive)?.content }?.filter { it.isNotBlank() }
                .orEmpty().ifEmpty { listOf("1.1.1.1") }
            val settings = profile.obj("soarSettings")
            val result = CatDnsProfile(
                engine = engine,
                domains = domain,
                encryptionKey = key,
                resolvers = list.joinToString("\n"),
                soarTransport = settings.str("transport") ?: "auto",
                soarDiscovery = settings.bool("discovery") ?: true,
                soarCountry = settings.str("country") ?: "IR",
            ).normalized()
            if (result.problem != null) return null
            return name to result
        }
        val key = server.str("encryption_key")?.trim().orEmpty()
        if (key.isEmpty()) return null
        val method = (server.int("encryption_method") ?: 1).coerceIn(0, 5)
        val result = CatDnsProfile(
            engine = engine,
            domains = domain,
            encryptionKey = key,
            encryptionMethod = method,
            resolvers = profile.str("resolvers")?.trim().orEmpty(),
        ).normalized()
        if (result.problem != null) return null
        return name to result
    }

    private fun resolverText(options: JsonObject?): String {
        val array = options?.get("resolvers") as? JsonArray ?: return ""
        return array.mapNotNull { (it as? JsonPrimitive)?.content }.joinToString("\n")
    }

    private fun JsonObject?.str(key: String): String? = runCatching {
        this?.get(key)?.jsonPrimitive?.content
    }.getOrNull()

    private fun JsonObject?.bool(key: String): Boolean? = runCatching {
        this?.get(key)?.jsonPrimitive?.booleanOrNull
    }.getOrNull()

    private fun JsonObject?.int(key: String): Int? = runCatching {
        this?.get(key)?.jsonPrimitive?.intOrNull
    }.getOrNull()

    private fun JsonObject?.obj(key: String): JsonObject? = runCatching {
        this?.get(key)?.jsonObject
    }.getOrNull()

    private fun parseQuery(query: String): Map<String, String> {
        if (query.isEmpty()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        query.split('&').forEach { part ->
            if (part.isEmpty()) return@forEach
            val key = decode(part.substringBefore('=')).lowercase()
            val value = decode(part.substringAfter('=', ""))
            if (key.isNotEmpty() && key !in out) out[key] = value
        }
        return out
    }

    private fun encode(value: String): String = buildString {
        for (byte in value.encodeToByteArray()) {
            val c = byte.toInt() and 0xff
            val ch = c.toChar()
            if (ch.isLetterOrDigit() || ch in "-._~") append(ch)
            else append('%').append(c.toString(16).uppercase().padStart(2, '0'))
        }
    }

    private fun decode(value: String): String {
        if ('%' !in value && '+' !in value) return value
        val bytes = ArrayList<Byte>(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '%' && i + 2 < value.length) {
                val code = value.substring(i + 1, i + 3).toIntOrNull(16)
                if (code != null) {
                    bytes.add(code.toByte())
                    i += 3
                    continue
                }
            }
            if (ch == '+') bytes.add(' '.code.toByte())
            else value.substring(i, i + 1).encodeToByteArray().forEach { bytes.add(it) }
            i++
        }
        return bytes.toByteArray().decodeToString()
    }

    private fun encodeBase64(text: String): String =
        kotlin.io.encoding.Base64.UrlSafe.withPadding(kotlin.io.encoding.Base64.PaddingOption.ABSENT)
            .encode(text.encodeToByteArray())

    private fun decodeBase64(text: String): String? = runCatching {
        kotlin.io.encoding.Base64.UrlSafe.withPadding(kotlin.io.encoding.Base64.PaddingOption.ABSENT_OPTIONAL)
            .decode(text.substringBefore('#').trimEnd('=')).decodeToString()
    }.getOrNull() ?: runCatching {
        kotlin.io.encoding.Base64.withPadding(kotlin.io.encoding.Base64.PaddingOption.ABSENT_OPTIONAL)
            .decode(text.substringBefore('#').trimEnd('=')).decodeToString()
    }.getOrNull()
}

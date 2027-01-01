package com.v2ray.ang.dto

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.util.Locale

/**
 * CatNG UAC profile options, stored as JSON in [com.v2ray.ang.dto.entities.ProfileItem.uacOptions].
 * The options are engine-specific but kept in one small JSON object so backups keep them.
 */
data class UacProfileOptions(
    /** Resolved uplink used by UAC Xray (vless:// or trojan://). */
    val xrayUri: String = "",
    /** UAC Free-Configs source URL used to refresh [xrayUri]. */
    val xraySourceUrl: String = DEFAULT_XRAY_SOURCE,
    /** UAC Tor exit country, ISO-3166 alpha-2 or blank for automatic. */
    val torExitCountry: String = "",
    /** auto / webtunnel / obfs4. */
    val torTransport: String = "auto",
    /** Optional custom torrc `Bridge` lines, one per line. */
    val torBridges: String = "",
    /** masque / wireguard. */
    val powProtocol: String = "masque",
    /** h3 / h2. */
    val powMasqueTransport: String = "h3",
    /** turbo / balanced / thorough. */
    val powScanMode: String = "balanced",
    val powH2Fragment: Boolean = true,
    /** h2 / h3_stun. */
    val directTransport: String = "h2",
    /** turbo / balanced / thorough. */
    val directScanMode: String = "balanced",
) {
    fun normalized(): UacProfileOptions = copy(
        xrayUri = xrayUri.trim(),
        xraySourceUrl = xraySourceUrl.trim().ifBlank { DEFAULT_XRAY_SOURCE },
        torExitCountry = normalizeCountry(torExitCountry),
        torTransport = torTransport.trim().lowercase(Locale.ROOT).takeIf { it in TOR_TRANSPORTS } ?: "auto",
        torBridges = torBridges.trim(),
        powProtocol = powProtocol.trim().lowercase(Locale.ROOT).takeIf { it in POW_PROTOCOLS } ?: "masque",
        powMasqueTransport = powMasqueTransport.trim().lowercase(Locale.ROOT).takeIf { it in MASQUE_TRANSPORTS } ?: "h3",
        powScanMode = powScanMode.trim().lowercase(Locale.ROOT).takeIf { it in SCAN_MODES } ?: "balanced",
        directTransport = directTransport.trim().lowercase(Locale.ROOT).takeIf { it in DIRECT_TRANSPORTS } ?: "h2",
        directScanMode = directScanMode.trim().lowercase(Locale.ROOT).takeIf { it in SCAN_MODES } ?: "balanced",
    )

    fun toJson(): String = toJsonObject().toString()

    fun toJsonObject(): JsonObject = JsonObject().apply {
        addProperty("xrayUri", xrayUri)
        addProperty("xraySourceUrl", xraySourceUrl)
        addProperty("torExitCountry", torExitCountry)
        addProperty("torTransport", torTransport)
        addProperty("torBridges", torBridges)
        addProperty("powProtocol", powProtocol)
        addProperty("powMasqueTransport", powMasqueTransport)
        addProperty("powScanMode", powScanMode)
        addProperty("powH2Fragment", powH2Fragment)
        addProperty("directTransport", directTransport)
        addProperty("directScanMode", directScanMode)
    }

    companion object {
        const val DEFAULT_XRAY_SOURCE = "https://raw.githubusercontent.com/patterniha/Free-Configs/main/configs.txt"
        val TOR_TRANSPORTS = setOf("auto", "webtunnel", "obfs4")
        val POW_PROTOCOLS = setOf("masque", "wireguard")
        val MASQUE_TRANSPORTS = setOf("h3", "h2")
        val DIRECT_TRANSPORTS = setOf("h2", "h3_stun")
        val SCAN_MODES = setOf("turbo", "balanced", "thorough")

        fun fromJson(text: String?, normalize: Boolean = true): UacProfileOptions {
            val parsed = parse(text)
            return if (normalize) parsed.normalized() else parsed
        }

        private fun parse(text: String?): UacProfileOptions {
            if (text.isNullOrBlank()) return UacProfileOptions()
            val root = try {
                JsonParser.parseString(text).takeIf { it.isJsonObject }?.asJsonObject ?: return UacProfileOptions()
            } catch (_: RuntimeException) {
                return UacProfileOptions()
            }
            return UacProfileOptions(
                xrayUri = root.string("xrayUri", ""),
                xraySourceUrl = root.string("xraySourceUrl", DEFAULT_XRAY_SOURCE),
                torExitCountry = root.string("torExitCountry", ""),
                torTransport = root.string("torTransport", "auto"),
                torBridges = root.string("torBridges", ""),
                powProtocol = root.string("powProtocol", "masque"),
                powMasqueTransport = root.string("powMasqueTransport", "h3"),
                powScanMode = root.string("powScanMode", "balanced"),
                powH2Fragment = runCatching { root.get("powH2Fragment")?.asBoolean ?: true }.getOrDefault(true),
                directTransport = root.string("directTransport", "h2"),
                directScanMode = root.string("directScanMode", "balanced"),
            )
        }

        fun normalizeCountry(value: String?): String {
            val code = value?.trim()?.uppercase(Locale.ROOT).orEmpty()
            return if (code.length == 2 && code.all { it in 'A'..'Z' }) code else ""
        }

        private fun JsonObject.string(key: String, fallback: String): String =
            runCatching { get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString }
                .getOrNull() ?: fallback
    }
}

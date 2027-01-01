package dev.cluvex.zedsecure.domain.config

import kotlinx.serialization.Serializable

/**
 * One of the four engines from UAC SNI Spoofer, carried into CatNG:
 * UAC Xray (a patched Xray around a VLESS/Trojan uplink), UAC Tor (Tor with WebTunnel/obfs4
 * bridges), UAC PoW (a WireGuard-over-MASQUE tunnel that proves work to the gateway) and
 * UAC Direct (MASQUE over HTTP/2 or HTTP/3-stun).
 *
 * The fields mirror CatNG Android's [com.v2ray.ang.dto.UacProfileOptions].
 */
@Serializable
data class UacProfile(
    val engine: String = ENGINE_TOR,
    val xrayUri: String = "",
    val xraySourceUrl: String = DEFAULT_XRAY_SOURCE,
    val torExitCountry: String = "",
    val torTransport: String = "auto",
    val torBridges: String = "",
    val powProtocol: String = "masque",
    val powMasqueTransport: String = "h3",
    val powScanMode: String = "balanced",
    val powH2Fragment: Boolean = true,
    val directTransport: String = "h2",
    val directScanMode: String = "balanced",
) {
    val engineId: String get() = normalizeEngine(engine)

    val engineTitle: String
        get() = when (engineId) {
            ENGINE_XRAY -> "UAC Xray"
            ENGINE_TOR -> "UAC Tor"
            ENGINE_POW -> "UAC PoW"
            else -> "UAC Direct"
        }

    val label: String get() = engineTitle

    fun normalized(): UacProfile = copy(
        engine = engineId,
        xrayUri = xrayUri.trim(),
        xraySourceUrl = xraySourceUrl.trim().ifBlank { DEFAULT_XRAY_SOURCE },
        torExitCountry = normalizeCountry(torExitCountry),
        torTransport = torTransport.trim().lowercase().takeIf { it in TOR_TRANSPORTS } ?: "auto",
        torBridges = torBridges.trim(),
        powProtocol = powProtocol.trim().lowercase().takeIf { it in POW_PROTOCOLS } ?: "masque",
        powMasqueTransport = powMasqueTransport.trim().lowercase().takeIf { it in MASQUE_TRANSPORTS } ?: "h3",
        powScanMode = powScanMode.trim().lowercase().takeIf { it in SCAN_MODES } ?: "balanced",
        directTransport = directTransport.trim().lowercase().takeIf { it in DIRECT_TRANSPORTS } ?: "h2",
        directScanMode = directScanMode.trim().lowercase().takeIf { it in SCAN_MODES } ?: "balanced",
    )

    /** Why the profile cannot start, or null when it is valid. */
    val problem: String?
        get() {
            if (engineId != ENGINE_XRAY) return null
            val uri = xrayUri.trim()
            if (uri.isEmpty()) return "Paste a vless:// or trojan:// uplink for UAC Xray"
            val lower = uri.lowercase()
            if (!lower.startsWith("vless://") && !lower.startsWith("trojan://")) {
                return "UAC Xray needs a vless:// or trojan:// uplink"
            }
            return runCatching { ConfigParser.parse(uri) }.fold(
                onSuccess = { null },
                onFailure = { it.message ?: "The Xray uplink could not be read" },
            )
        }

    val isValid: Boolean get() = problem == null

    /** Host of the underlying Xray/Tor profile for the list rows. */
    fun displayAddress(): String = when (engineId) {
        ENGINE_XRAY -> xrayUri.substringAfter("://").substringBefore('@').substringBefore('/').substringBefore('?')
            .substringBefore(':').ifBlank { "uac-xray" }
        ENGINE_TOR -> if (torExitCountry.isBlank()) "uac-tor" else "uac-tor · $torExitCountry"
        ENGINE_POW -> "uac-pow · ${powMasqueTransport.uppercase()}"
        else -> "uac-direct · $directTransport"
    }

    companion object {
        const val ENGINE_XRAY = "xray"
        const val ENGINE_TOR = "tor"
        const val ENGINE_POW = "pow"
        const val ENGINE_DIRECT = "direct"
        const val DEFAULT_XRAY_SOURCE = "https://raw.githubusercontent.com/patterniha/Free-Configs/main/configs.txt"
        val ENGINES = listOf(ENGINE_XRAY, ENGINE_TOR, ENGINE_POW, ENGINE_DIRECT)
        val TOR_TRANSPORTS = setOf("auto", "webtunnel", "obfs4")
        val POW_PROTOCOLS = setOf("masque", "wireguard")
        val MASQUE_TRANSPORTS = setOf("h3", "h2")
        val DIRECT_TRANSPORTS = setOf("h2", "h3_stun")
        val SCAN_MODES = setOf("turbo", "balanced", "thorough")

        fun normalizeEngine(value: String?): String =
            value?.trim()?.lowercase()?.takeIf { it in ENGINES } ?: ENGINE_TOR

        fun normalizeCountry(value: String?): String {
            val code = value?.trim()?.uppercase().orEmpty()
            return if (code.length == 2 && code.all { it in 'A'..'Z' }) code else ""
        }
    }
}

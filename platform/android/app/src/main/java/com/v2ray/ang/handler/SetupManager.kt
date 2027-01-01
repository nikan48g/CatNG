package com.v2ray.ang.handler

import android.content.Context
import android.os.Build
import android.telephony.TelephonyManager
import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.entities.RulesetItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

/** Persisted state of CatNG's first-run setup. */
object SetupPreferences {
    fun isDone(): Boolean = MmkvManager.decodeSettingsBool(AppConfig.PREF_SETUP_DONE, false)

    fun setDone(done: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_SETUP_DONE, done)
    }

    fun regionCode(): String = MmkvManager.decodeSettingsString(AppConfig.PREF_REGION_CODE, "").orEmpty().trim().uppercase()

    fun setRegionCode(code: String) {
        MmkvManager.encodeSettings(AppConfig.PREF_REGION_CODE, code.trim().uppercase())
    }
}

/** Country names, flags and the country list used by the region step. */
object RegionNames {
    private val cachedCodes: List<String> by lazy {
        val locale = Locale.getDefault()
        Locale.getISOCountries().toList().sortedBy { code ->
            runCatching { Locale.Builder().setRegion(code).build().getDisplayCountry(locale) }
                .getOrNull().orEmpty().ifBlank { code }.lowercase(locale)
        }
    }

    fun codes(): List<String> = cachedCodes

    fun name(code: String): String {
        val upper = code.trim().uppercase(Locale.ROOT)
        if (upper.length != 2) return upper
        return runCatching {
            Locale.Builder().setRegion(upper).build().getDisplayCountry(Locale.getDefault())
        }.getOrNull().orEmpty().ifBlank { upper }
    }

    /** Regional-indicator flag character pair for the country code. */
    fun flag(code: String): String {
        val upper = code.trim().uppercase(Locale.ROOT)
        if (upper.length != 2 || upper.any { it !in 'A'..'Z' }) return upper
        val base = 0x1F1E6
        return buildString {
            upper.forEach { ch -> appendCodePoint(base + (ch - 'A')) }
        }
    }

    fun isValidCode(code: String): Boolean = code.trim().length == 2 && code.trim().all { it in 'a'..'z' || it in 'A'..'Z' }
}

data class RegionGuess(val code: String, val source: String)

/** Detects the user's country from the SIM, the mobile network, the system locale and the internet. */
object RegionDetection {
    fun localGuesses(context: Context): List<RegionGuess> = buildList {
        runCatching {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            if (tm != null) {
                val sim = tm.simCountryIso?.uppercase(Locale.ROOT).orEmpty()
                if (RegionNames.isValidCode(sim)) add(RegionGuess(sim, "sim"))
                val network = tm.networkCountryIso?.uppercase(Locale.ROOT).orEmpty()
                if (RegionNames.isValidCode(network)) add(RegionGuess(network, "mobile"))
            }
        }
        runCatching {
            val configLocale = if (Build.VERSION.SDK_INT >= 24) context.resources.configuration.locales[0] else Locale.getDefault()
            val c1 = configLocale.country.uppercase(Locale.ROOT)
            if (RegionNames.isValidCode(c1)) add(RegionGuess(c1, "language"))
        }
        runCatching {
            val c2 = Locale.getDefault().country.uppercase(Locale.ROOT)
            if (RegionNames.isValidCode(c2)) add(RegionGuess(c2, "language"))
        }
        distinctBy { it.code }.take(4)
    }

    /** Best guess: SIM, then mobile network, then language. */
    fun bestLocal(context: Context): RegionGuess? = localGuesses(context).firstOrNull()

    /** Asks a small HTTPS endpoint for the country; returns null when offline or blocked. */
    suspend fun networkGuess(): String? = withContext(Dispatchers.IO) {
        val endpoints = listOf("https://api.country.is/" to "json", "https://ipapi.co/country/" to "text")
        for ((url, kind) in endpoints) {
            val result = runCatching {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4_000
                    readTimeout = 5_000
                    setRequestProperty("Accept", "application/json, text/plain")
                    setRequestProperty("User-Agent", "CatNG-Setup")
                }
                try {
                    if (connection.responseCode !in 200..299) return@runCatching null
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val code = if (kind == "json") {
                        Regex("\"country\\s*\"\\s*:\\s*\"([A-Za-z]{2})\"").find(body)?.groupValues?.get(1)
                    } else {
                        body.trim().take(2)
                    }
                    code?.uppercase(Locale.ROOT)?.takeIf { RegionNames.isValidCode(it) }
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
            if (result != null) return@withContext result
        }
        null
    }
}

/** Routing presets by region, ported from ZedSecure's routing presets. */
object SetupRouting {
    data class Options(
        val directLocal: Boolean = true,
        val blockAds: Boolean = true,
        val blockQuic: Boolean = true,
        val directTorrent: Boolean = true,
        val proxyAll: Boolean = false,
    )

    private const val TAG_DIRECT = "direct"
    private const val TAG_BLOCK = "block"
    private const val TAG_PROXY = "proxy"

    private fun rule(
        remarks: String,
        outboundTag: String,
        domain: List<String>? = null,
        ip: List<String>? = null,
        port: String? = null,
        network: String? = null,
        protocol: List<String>? = null,
    ) = RulesetItem(
        id = UUID.randomUUID().toString(),
        remarks = remarks,
        ip = ip,
        domain = domain,
        outboundTag = outboundTag,
        port = port,
        network = network,
        protocol = protocol,
        enabled = true,
        locked = false,
    )

    fun forRegion(code: String, options: Options): MutableList<RulesetItem> {
        val cc = code.trim().lowercase(Locale.ROOT).takeIf { it.length == 2 && it.all { ch -> ch in 'a'..'z' } }
        val out = mutableListOf<RulesetItem>()
        if (options.directTorrent && !options.proxyAll) {
            out += rule("Bypass BitTorrent", TAG_DIRECT, protocol = listOf("bittorrent"))
        }
        if (options.blockQuic) {
            out += rule("Block UDP 443 (QUIC)", TAG_BLOCK, port = "443", network = "udp")
        }
        if (options.blockAds) {
            out += rule("Block ads", TAG_BLOCK, domain = listOf("geosite:category-ads-all"))
        }
        out += rule("Direct LAN IP", TAG_DIRECT, ip = listOf("geoip:private"))
        out += rule("Direct LAN domains", TAG_DIRECT, domain = listOf("geosite:private"))
        if (options.proxyAll || cc == null) {
            out += rule("Proxy everything else", TAG_PROXY, port = "0-65535")
            return out
        }
        if (!options.directLocal) return out
        when (cc) {
            "ir" -> {
                out += rule("Bypass Iran domains", TAG_DIRECT, domain = listOf("domain:ir", "geosite:category-ir"))
                out += rule("Bypass Iran IP", TAG_DIRECT, ip = listOf("geoip:ir"))
            }
            "cn" -> {
                out += rule("Proxy Google", TAG_PROXY, domain = listOf("geosite:google"))
                out += rule("Bypass China IP", TAG_DIRECT, ip = listOf("geoip:cn"))
                out += rule("Bypass China domains", TAG_DIRECT, domain = listOf("geosite:cn"))
            }
            "ru" -> {
                out += rule("Bypass Russia domains", TAG_DIRECT, domain = listOf("geosite:category-ru"))
                out += rule("Bypass Russia IP", TAG_DIRECT, ip = listOf("geoip:ru"))
            }
            else -> {
                val upper = cc.uppercase(Locale.ROOT)
                out += rule("Bypass $upper domains", TAG_DIRECT, domain = listOf("domain:$cc"))
                out += rule("Bypass $upper IP", TAG_DIRECT, ip = listOf("geoip:$cc"))
            }
        }
        return out
    }

    /** Writes the region preset for [code] while preserving locked rules. */
    fun apply(code: String, options: Options): Boolean =
        SettingsManager.applySetupRoutingRulesets(forRegion(code, options)) != null

    private fun isAdsRule(rule: RulesetItem): Boolean =
        rule.outboundTag == TAG_BLOCK && rule.domain.orEmpty().any { it.contains("category-ads-all", ignoreCase = true) }

    fun hasBlockAds(): Boolean = MmkvManager.decodeRoutingRulesets().orEmpty().any { it.enabled && isAdsRule(it) }

    /** Adds or removes the "Block ads" rule in place, keeping the rest of the routing list. */
    fun setBlockAds(enabled: Boolean): Boolean {
        val stored = MmkvManager.decodeRoutingRulesets().orEmpty()
        val withoutAds = stored.filterNot { isAdsRule(it) }.toMutableList()
        if (enabled) {
            val template = stored.firstOrNull { isAdsRule(it) } ?: rule("Block ads", TAG_BLOCK, domain = listOf("geosite:category-ads-all"))
            // Keep ads blocking near the top, after any torrent/QUIC rules, as the presets do.
            val insertAt = withoutAds.indexOfFirst { r ->
                val text = (r.remarks.orEmpty() + r.port.orEmpty()).lowercase(Locale.ROOT)
                text.contains("bittorrent") || text.contains("quic") || text.contains("443")
            }.let { if (it >= 0) it + 1 else 0 }
            val copy = template.copy(enabled = true)
            withoutAds.add(insertAt.coerceIn(0, withoutAds.size), copy)
        }
        return SettingsManager.applySetupRoutingRulesets(withoutAds) != null
    }
}

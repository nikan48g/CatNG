package com.v2ray.ang.core

import android.content.Context
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.v2ray.ang.dto.UacProfileOptions
import java.io.File
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream

/** Generates UAC native-core configuration without pulling in UAC's Android UI layer. */
internal object UacRuntimeConfig {
    private val SNI_CANDIDATES = listOf(
        "chatgpt.com", "www.chatgpt.com", "chat.openai.com", "ws.chatgpt.com", "openai.com",
        "cloudflare.com", "www.cloudflare.com", "dash.cloudflare.com", "one.one.one.one",
        "github.com", "api.github.com", "raw.githubusercontent.com", "speedtest.net",
        "hcaptcha.com", "www.hcaptcha.com", "cloudflareinsights.com", "npmjs.com",
        "sourceforge.net", "sciencedirect.com", "researchgate.net", "elsevier.com",
        "scopus.com", "tandfonline.com", "chess.com", "grok.com", "yahoo.com",
        "vercel.com", "cloudflare-ech.com", "consumer-masque.cloudflareclient.com",
    )

    fun powConfig(context: Context, options: UacProfileOptions, port: Int): String {
        val dir = File(context.filesDir, "uac-pow").apply { mkdirs() }
        val identity = File(dir, "identity.toml")
        val wg = File(dir, "wireguard.toml")
        return JsonObject().apply {
            addProperty("config_path", identity.absolutePath)
            addProperty("wireguard_config_path", wg.absolutePath)
            addProperty("protocol", options.powProtocol)
            addProperty("listen", "127.0.0.1:$port")
            addProperty("masque_transport", options.powMasqueTransport)
            addProperty("scan_mode", options.powScanMode)
            addProperty("ip_scan", "v4")
            addProperty("endpoint_discovery", "fresh")
            addProperty("endpoint_cache_path", File(dir, "masque-cache.json").absolutePath)
            addProperty("api_camo", "auto")
            addProperty("log_level", "info")
            addProperty("perf_profile", "high")
            addProperty("h2_fragmentation", options.powH2Fragment)
            addProperty("tls_curve_preset", "chrome")
            addProperty("retry_obfuscation_profiles", true)
            addProperty("gateway", false)
            add("pow_h2_candidates", JsonArray().apply { SNI_CANDIDATES.forEach { add(it) } })
        }.toString()
    }

    fun directConfig(context: Context, options: UacProfileOptions, port: Int): String {
        val dir = File(context.filesDir, "uac-direct").apply { mkdirs() }
        val carrier = File(dir, "carrier.toml")
        val wg = File(dir, "wireguard.toml")
        return JsonObject().apply {
            addProperty("config_path", carrier.absolutePath)
            addProperty("wireguard_config_path", wg.absolutePath)
            addProperty("protocol", "masque")
            addProperty("listen", "127.0.0.1:$port")
            addProperty("masque_transport", options.directTransport)
            addProperty("scan_mode", options.directScanMode)
            addProperty("ip_scan", "v4")
            addProperty("endpoint_discovery", "fresh")
            addProperty("api_camo", "auto")
            addProperty("log_level", "info")
            addProperty("h2_fragmentation", true)
            addProperty("tls_curve_preset", "chrome")
            addProperty("perf_profile", "high")
            addProperty("h2_large_windows", true)
            addProperty("h2_socket_tuning", true)
            addProperty("direct_h2_sni", "auto")
            add("pow_h2_candidates", JsonArray().apply { SNI_CANDIDATES.forEach { add(it) } })
        }.toString()
    }

    fun torWorkDir(context: Context): File = File(context.filesDir, "uac-tor").apply { mkdirs() }

    fun extractTorGeoFiles(context: Context, workDir: File): Pair<File, File> {
        val geoip = File(workDir, "geoip")
        val geoip6 = File(workDir, "geoip6")
        extractAsset(context, "tor/geoip.gz", geoip)
        extractAsset(context, "tor/geoip6.gz", geoip6)
        return geoip to geoip6
    }

    private fun extractAsset(context: Context, asset: String, destination: File) {
        if (destination.isFile && destination.length() > 0L) return
        runCatching {
            context.assets.open(asset).use { raw ->
                GZIPInputStream(raw).use { input ->
                    FileOutputStream(destination).use { out -> input.copyTo(out) }
                }
            }
        }
    }

    fun torrc(context: Context, options: UacProfileOptions, port: Int): String {
        val workDir = torWorkDir(context)
        val dataDir = File(workDir, "data").apply { mkdirs() }
        val cacheDir = File(workDir, "cache").apply { mkdirs() }
        val (geoip, geoip6) = extractTorGeoFiles(context, workDir)
        val plugin = File(context.applicationInfo.nativeLibraryDir, "libwebtunnel.so")
        val custom = options.torBridges.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val bundled = bundledTorBridges(context).filter { bridge ->
            when (options.torTransport) {
                "webtunnel" -> bridge.startsWith("webtunnel ", true)
                "obfs4" -> bridge.startsWith("obfs4 ", true)
                else -> bridge.startsWith("webtunnel ", true) || bridge.startsWith("obfs4 ", true)
            }
        }
        val bridges = (custom + bundled).distinctBy { it.lowercase() }
        return buildString {
            appendLine("DataDirectory ${dataDir.absolutePath}")
            appendLine("RunAsDaemon 0")
            appendLine("ClientOnly 1")
            appendLine("AvoidDiskWrites 0")
            if (geoip.isFile) appendLine("GeoIPFile ${geoip.absolutePath}")
            if (geoip6.isFile) appendLine("GeoIPv6File ${geoip6.absolutePath}")
            appendLine("SocksPort 127.0.0.1:$port")
            appendLine("SafeLogging 1")
            appendLine("Log notice stdout")
            appendLine("DormantCanceledByStartup 1")
            appendLine("LearnCircuitBuildTimeout 1")
            appendLine("CircuitBuildTimeout 12")
            appendLine("KeepalivePeriod 60")
            appendLine("ConfluxEnabled 1")
            appendLine("ReducedConnectionPadding 1")
            appendLine("FetchDirInfoEarly 1")
            appendLine("FetchDirInfoExtraEarly 1")
            appendLine("__ReloadTorrcOnSIGHUP 0")
            if (options.torExitCountry.isNotBlank()) {
                appendLine("ExitNodes {${options.torExitCountry}}")
                appendLine("StrictNodes 0")
            }
            if (bridges.isNotEmpty()) {
                appendLine("UseBridges 1")
                appendLine("UpdateBridgesFromAuthority 0")
                appendLine("AssumeReachable 1")
                appendLine("ClientUseIPv6 0")
                appendLine(
                    "ClientTransportPlugin webtunnel,snowflake,obfs4 exec ${plugin.absolutePath} " +
                        "-frag=auto -fraglen=5 -fragdelay=0"
                )
                bridges.forEach { line ->
                    appendLine(if (line.startsWith("Bridge ", true)) line else "Bridge $line")
                }
            }
        }
    }

    private fun bundledTorBridges(context: Context): List<String> =
        listOf("tor/bridges-webtunnel.txt", "tor/bridges-obfs4.txt").flatMap { path ->
            runCatching {
                context.assets.open(path).bufferedReader().useLines { lines ->
                    lines.map { it.trim() }
                        .filter { it.isNotEmpty() && !it.startsWith("#") }
                        .map { it.removePrefix("Bridge ").trim() }
                        .toList()
                }
            }.getOrDefault(emptyList())
        }
}

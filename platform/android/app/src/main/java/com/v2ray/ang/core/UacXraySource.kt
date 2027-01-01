package com.v2ray.ang.core

import com.v2ray.ang.dto.UacProfileOptions
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.fmt.TrojanFmt
import com.v2ray.ang.fmt.VlessFmt
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

/**
 * Resolves the uplink for a UAC Xray profile. UAC's first engine automatically takes a
 * vless/trojan config from the public Free-Configs feed and connects through the Xray core.
 * CatNG keeps the chosen URI in the profile so connecting does not depend on the editor or
 * network being available at start time.
 */
object UacXraySource {
    private const val MAX_BYTES = 2 * 1024 * 1024
    private const val REACHABLE_CANDIDATES = 12
    private const val PROBE_TIMEOUT_MS = 900

    fun parseUri(uri: String): ProfileItem? {
        val text = uri.trim()
        if (text.isEmpty()) return null
        return runCatching {
            when {
                text.startsWith("vless://", ignoreCase = true) ->
                    VlessFmt.parse(text)?.takeIf { it.configType == EConfigType.VLESS }
                text.startsWith("trojan://", ignoreCase = true) ->
                    TrojanFmt.parse(text).takeIf { it.configType == EConfigType.TROJAN }
                else -> null
            }
        }.getOrNull()
    }

    fun fetchBest(source: String): Result<String> = runCatching {
        val input = source.trim().ifBlank { UacProfileOptions.DEFAULT_XRAY_SOURCE }
        if (input.startsWith("vless://", true) || input.startsWith("trojan://", true)) {
            return@runCatching input
        }
        val body = download(input)
        val candidates = body.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("vless://", true) || it.startsWith("trojan://", true) }
            .distinctBy { it.substringBefore('#') }
            .mapNotNull { line -> parseUri(line)?.let { line to it } }
            .toList()
        require(candidates.isNotEmpty()) { "No vless/trojan config found in UAC source" }
        val selected = candidates.take(REACHABLE_CANDIDATES).firstOrNull { (_, profile) -> reachable(profile) }
            ?: candidates.first()
        selected.first
    }

    private fun download(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 8_000
        connection.readTimeout = 12_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "CatNG-UAC/1.2")
        try {
            val code = connection.responseCode
            check(code in 200..299) { "HTTP $code from UAC source" }
            val out = java.io.ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    check(out.size() + n <= MAX_BYTES) { "UAC config list is too large" }
                    out.write(buffer, 0, n)
                }
            }
            return out.toString("UTF-8")
        } finally {
            connection.disconnect()
        }
    }

    private fun reachable(profile: ProfileItem): Boolean {
        val host = profile.server?.trim().orEmpty()
        val port = profile.serverPort?.toIntOrNull() ?: return false
        if (host.isBlank() || port !in 1..65535) return false
        return runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), PROBE_TIMEOUT_MS)
                true
            }
        }.getOrDefault(false)
    }
}

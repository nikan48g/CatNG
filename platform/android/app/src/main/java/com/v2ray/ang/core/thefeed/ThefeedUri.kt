package com.v2ray.ang.core.thefeed

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * Builds and parses `thefeed://` share links with the same rules as Thefeed's web UI
 * (`profiles.js` buildProfileUri / import / sanitizeNickname).
 */
object ThefeedUri {
    const val SCHEME = "thefeed://"
    const val NICKNAME_MAX = 32

    data class Parsed(
        val domain: String,
        val key: String,
        val nickname: String,
        val serverKey: String,
        val extraDomains: List<String>,
        val resolvers: List<String>,
    )

    enum class ServerKeyState { NONE, OK, INVALID }

    private val uriNicknameRegex = Regex(
        "thefeed://[^\\s?#]+(?:\\?[^\\s#]*)?(?:[?&]n=([^&\\s#]*))",
        RegexOption.IGNORE_CASE,
    )
    private val forbiddenNicknameChars = Regex("[\\u0000-\\u001F\\u007F\\u200B-\\u200F\\u2028\\u2029\\uFEFF]")

    /**
     * Parses a shared URI. Returns null for a malformed URI or a missing domain/key, matching
     * the web importer's `uri_missing` / import error paths.
     */
    fun parse(raw: String): Parsed? {
        val uri = raw.trim()
        if (!uri.startsWith(SCHEME)) return null
        val body = uri.substring(SCHEME.length)
        val qIdx = body.indexOf('?')
        val path = if (qIdx >= 0) body.substring(0, qIdx) else body
        val params = if (qIdx >= 0) body.substring(qIdx + 1) else ""
        val parts = path.split('/')
        val domain = decodeComponent(parts.getOrElse(0) { "" }) ?: return null
        val key = decodeComponent(parts.getOrElse(1) { "" }) ?: return null
        if (domain.isEmpty() || key.isEmpty()) return null

        var resolvers = emptyList<String>()
        var sharedNickname = ""
        var serverKey = ""
        var extraDomains = emptyList<String>()

        for (kv in params.split('&')) {
            val eq = kv.indexOf('=')
            if (eq < 0) continue
            val name = kv.substring(0, eq)
            val value = kv.substring(eq + 1)
            when (name) {
                "r" -> if (value.isNotEmpty()) {
                    val decoded = decodeComponent(value) ?: return null
                    resolvers = decoded.split(',').filter { it.isNotEmpty() }
                }

                "n" -> if (value.isNotEmpty()) {
                    sharedNickname = decodeComponent(value).orEmpty()
                }

                "sk" -> if (value.isNotEmpty()) {
                    serverKey = value.trim()
                }

                "d" -> if (value.isNotEmpty()) {
                    // Upstream ignores a malformed d= instead of failing the import.
                    val decoded = decodeComponent(value) ?: continue
                    extraDomains = decoded.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                }
            }
        }

        return Parsed(
            domain = domain,
            key = key,
            nickname = sanitizeNickname(sharedNickname),
            serverKey = serverKey,
            extraDomains = extraDomains,
            resolvers = resolvers,
        )
    }

    fun build(
        profile: ThefeedProfile,
        selectedResolvers: List<String> = emptyList(),
    ): String {
        val config = profile.config
        if (config.domain.isEmpty()) return ""
        val compact = selectedResolvers.joinToString(",") { it.replace(Regex(":53$"), "") }
        val params = ArrayList<String>(4)

        val nick = profile.nickname.trim().take(NICKNAME_MAX)
        if (nick.isNotEmpty() && nick != config.domain) {
            params += "n=" + encodeComponent(nick)
        }
        val serverKey = config.serverKeyOrEmpty
        if (serverKey.isNotEmpty()) {
            params += "sk=$serverKey"
        }
        if (config.extraDomainsOrEmpty.isNotEmpty()) {
            params += "d=" + encodeComponent(config.extraDomainsOrEmpty.joinToString(","))
        }
        // r= always goes last so a truncated link only loses trailing resolvers.
        params += "r=" + encodeComponent(compact).replace("%3A", ":")

        return SCHEME + encodeComponent(config.domain) + "/" + encodeComponent(config.key) +
            "?" + params.joinToString("&")
    }

    /** Mirrors the web UI's sanitizeNickname. */
    fun sanitizeNickname(raw: String): String {
        var value = raw
        val match = uriNicknameRegex.find(value)
        val captured = match?.groupValues?.getOrNull(1)
        if (!captured.isNullOrEmpty()) {
            value = decodeComponent(captured.replace("+", " ")) ?: captured
        }
        val clipboard = value.indexOf("\uD83D\uDCCB") // 📋 U+1F4CB
        if (clipboard >= 0) value = value.substring(0, clipboard)
        value = forbiddenNicknameChars.replace(value, "")
        value = collapseJsWhitespace(value)
        return value.take(NICKNAME_MAX)
    }

    /**
     * JavaScript `replace(/\s+/g, ' ').trim()`. Android's ICU regex rejects Java's `(?U)` flag
     * (and default `\s` is ASCII-only), so whitespace is collapsed by hand using JS's `\s` set.
     */
    private fun collapseJsWhitespace(raw: String): String {
        val out = StringBuilder(raw.length)
        var pendingSpace = false
        for (c in raw) {
            if (isJsWhitespace(c)) {
                if (out.isNotEmpty()) pendingSpace = true
            } else {
                if (pendingSpace) {
                    out.append(' ')
                    pendingSpace = false
                }
                out.append(c)
            }
        }
        return out.toString()
    }

    private fun isJsWhitespace(c: Char): Boolean = when (c) {
        ' ', '\t', '\n', '\u000B', '\u000C', '\r', '\u00A0', '\u1680',
        '\u2028', '\u2029', '\u202F', '\u205F', '\u3000', '\uFEFF' -> true
        in '\u2000'..'\u200A' -> true
        else -> false
    }

    /** Same shape the engine's `validDomains` accepts: 1–253 of `[A-Za-z0-9._-]`. */
    fun validDomain(raw: String): Boolean {
        if (raw.isEmpty() || raw.length > 253) return false
        return raw.all { c ->
            (c in 'A'..'Z') || (c in 'a'..'z') || (c in '0'..'9') || c == '.' || c == '_' || c == '-'
        }
    }

    fun serverKeyByteLength(key: String?): Int {
        if (key.isNullOrEmpty()) return 0
        val normalized = key.replace('-', '+').replace('_', '/')
        val bytes = try {
            Base64.getDecoder().decode(padBase64(normalized))
        } catch (_: IllegalArgumentException) {
            return -1
        }
        return bytes.size
    }

    fun serverKeyState(key: String?): ServerKeyState = when {
        key.isNullOrEmpty() -> ServerKeyState.NONE
        serverKeyByteLength(key) == 32 -> ServerKeyState.OK
        else -> ServerKeyState.INVALID
    }

    private fun padBase64(value: String): String {
        val remainder = value.length % 4
        return if (remainder == 0) value else value + "=".repeat(4 - remainder)
    }

    /** JavaScript encodeURIComponent: keeps A-Z a-z 0-9 - _ . ! ~ * ' ( ) and percent-encodes UTF-8. */
    fun encodeComponent(raw: String): String {
        val bytes = raw.toByteArray(StandardCharsets.UTF_8)
        val out = StringBuilder(bytes.size * 3)
        for (b in bytes) {
            val c = b.toInt() and 0xFF
            if ((c in 'A'.code..'Z'.code) || (c in 'a'.code..'z'.code) || (c in '0'.code..'9'.code) ||
                c == '-'.code || c == '_'.code || c == '.'.code || c == '!'.code || c == '~'.code ||
                c == '*'.code || c == '\''.code || c == '('.code || c == ')'.code
            ) {
                out.append(c.toChar())
            } else {
                out.append('%')
                out.append(HEX[c ushr 4])
                out.append(HEX[c and 0x0F])
            }
        }
        return out.toString()
    }

    /** JavaScript decodeURIComponent: percent-decodes UTF-8, leaves '+' alone, rejects bad escapes. */
    fun decodeComponent(raw: String): String? {
        if ('%' !in raw) return raw
        val out = ByteArrayOutputStream(raw.length)
        var i = 0
        var plainStart = 0
        while (i < raw.length) {
            if (raw[i] != '%') {
                i++
                continue
            }
            if (i > plainStart) {
                out.write(raw.substring(plainStart, i).toByteArray(StandardCharsets.UTF_8))
            }
            if (i + 2 >= raw.length) return null
            val hi = hexValue(raw[i + 1])
            val lo = hexValue(raw[i + 2])
            if (hi < 0 || lo < 0) return null
            out.write((hi shl 4) or lo)
            i += 3
            plainStart = i
        }
        if (plainStart < raw.length) {
            out.write(raw.substring(plainStart).toByteArray(StandardCharsets.UTF_8))
        }
        val decoder = StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(out.toByteArray())).toString()
        } catch (_: CharacterCodingException) {
            null
        }
    }

    private fun hexValue(c: Char): Int = when (c) {
        in '0'..'9' -> c - '0'
        in 'a'..'f' -> c - 'a' + 10
        in 'A'..'F' -> c - 'A' + 10
        else -> -1
    }

    private val HEX = "0123456789ABCDEF".toCharArray()
}

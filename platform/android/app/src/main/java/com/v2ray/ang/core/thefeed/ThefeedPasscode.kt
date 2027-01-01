package com.v2ray.ang.core.thefeed

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Local state that belongs to the embedded Thefeed reader: the optional app passcode that
 * guards opening the reader, its language override and the one-time WebView cache marker.
 *
 * The passcode verifier is a salted PBKDF2-HMAC-SHA256 hash kept in private preferences. The
 * plaintext passcode is handed to the engine's `/api/tel/` lock endpoints by [com.v2ray.ang.ui.mobile.ThefeedBridge]
 * so the engine can still wrap its Telegram data key at rest.
 */
object ThefeedPasscode {
    private const val PREFS = "thefeed_prefs"
    private const val KEY_PASSCODE = "passcode_hash"
    private const val KEY_LANG = "feed_lang"
    private const val KEY_CACHE_VERSION = "web_cache_version"
    private const val SCHEME = "pbkdf2-sha256"
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16

    private val random = SecureRandom()

    fun hasPasscode(context: Context): Boolean =
        prefs(context).getString(KEY_PASSCODE, null) != null

    fun setPasscode(context: Context, password: String): Boolean {
        if (password.isEmpty()) return false
        return try {
            val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
            val hash = derive(password, salt, ITERATIONS)
            val encoded = listOf(
                SCHEME,
                ITERATIONS.toString(),
                Base64.getEncoder().encodeToString(salt),
                Base64.getEncoder().encodeToString(hash),
            ).joinToString("$")
            prefs(context).edit().putString(KEY_PASSCODE, encoded).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun checkPasscode(context: Context, password: String): Boolean {
        val stored = prefs(context).getString(KEY_PASSCODE, null) ?: return false
        return try {
            val parts = stored.split("$")
            if (parts.size != 4 || parts[0] != SCHEME) return false
            val iterations = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return false
            val salt = Base64.getDecoder().decode(parts[2])
            val expected = Base64.getDecoder().decode(parts[3])
            val actual = derive(password, salt, iterations)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    fun removePasscode(context: Context) {
        prefs(context).edit().remove(KEY_PASSCODE).apply()
    }

    fun getLang(context: Context): String =
        prefs(context).getString(KEY_LANG, "") ?: ""

    fun setLang(context: Context, lang: String) {
        prefs(context).edit().putString(KEY_LANG, lang.take(16)).apply()
    }

    /** True the first time this app version opens the reader, so stale cached assets get dropped once. */
    fun shouldClearWebCache(context: Context, versionCode: Int): Boolean {
        val prefs = prefs(context)
        if (prefs.getInt(KEY_CACHE_VERSION, -1) == versionCode) return false
        prefs.edit().putInt(KEY_CACHE_VERSION, versionCode).apply()
        return true
    }

    private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

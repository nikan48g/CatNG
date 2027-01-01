package com.v2ray.ang.ui.mobile

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Base64
import android.webkit.JavascriptInterface
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.WindowInsetsControllerCompat
import com.v2ray.ang.R
import com.v2ray.ang.core.thefeed.ThefeedManager
import com.v2ray.ang.core.thefeed.ThefeedPasscode
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * The subset of Thefeed's Android bridge (`window.Android`) that CatNG's reader needs: system bar
 * colors, language, lifecycle actions, app passcode, and handing files to system apps.
 *
 * The upstream streaming APK downloader is intentionally absent, so the web UI falls back to its
 * browser download path for Thefeed's own update check. Lock passcode hashing uses
 * [ThefeedPasscode]; the passphrase itself is passed to the engine's `/api/tel/` lock endpoints so
 * the Telegram data key can still be wrapped under it.
 */
class ThefeedBridge(
    private val activity: Activity,
    private val endpoint: () -> ThefeedManager.Endpoint?,
) {
    @JavascriptInterface
    fun isAndroid(): Boolean = true

    @JavascriptInterface
    fun setSystemBars(colorHex: String?, dark: Boolean) {
        val color = try {
            Color.parseColor(colorHex?.trim())
        } catch (_: Exception) {
            Color.parseColor(if (dark) "#0e1621" else "#f0f2f5")
        }
        activity.runOnUiThread {
            val window = activity.window
            @Suppress("DEPRECATION")
            window.statusBarColor = color
            @Suppress("DEPRECATION")
            window.navigationBarColor = color
            activity.findViewById<android.view.View>(android.R.id.content)?.setBackgroundColor(color)
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    @JavascriptInterface
    fun minimizeApp() {
        Handler(Looper.getMainLooper()).post { activity.moveTaskToBack(true) }
    }

    /**
     * "Close" from the web UI's back dialog: closes the reader only. Unlike upstream Thefeed,
     * CatNG must not kill the process, because the VPN/DNS service can be running in it.
     */
    @JavascriptInterface
    fun killApp() {
        Handler(Looper.getMainLooper()).post { activity.finish() }
    }

    @JavascriptInterface
    fun getLang(): String {
        val saved = ThefeedPasscode.getLang(activity)
        if (saved.isNotEmpty()) return saved
        val language = activity.resources.configuration.locales[0].language
        return if (language == "fa") "fa" else "en"
    }

    @JavascriptInterface
    fun setLang(lang: String) {
        ThefeedPasscode.setLang(activity, lang)
    }

    // region app passcode

    @JavascriptInterface
    fun hasPassword(): Boolean = ThefeedPasscode.hasPasscode(activity)

    @JavascriptInterface
    fun setPassword(password: String): Boolean {
        if (password.isEmpty()) return false
        if (!ThefeedPasscode.setPasscode(activity, password)) return false
        Thread({ telPost("/api/tel/lock", password) }, "thefeed-tel-lock").apply { isDaemon = true }.start()
        return true
    }

    @JavascriptInterface
    fun checkPassword(password: String): Boolean = ThefeedPasscode.checkPasscode(activity, password)

    @JavascriptInterface
    fun removePassword(currentPassword: String): Boolean {
        if (!ThefeedPasscode.checkPasscode(activity, currentPassword)) return false
        ThefeedPasscode.removePasscode(activity)
        telPost("/api/tel/lock/remove", null)
        return true
    }

    fun telUnlock(password: String): Boolean = telPost("/api/tel/unlock", password)

    private fun telPost(path: String, passphrase: String?): Boolean {
        val ep = endpoint() ?: return false
        return try {
            val conn = URL(ep.baseUrl + path).openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 5_000
            conn.readTimeout = 30_000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            val basic = Base64.encodeToString("thefeed:${ep.password}".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            conn.setRequestProperty("Authorization", "Basic $basic")
            conn.outputStream.use { out ->
                val body = if (passphrase == null) "{}" else JSONObject().put("passphrase", passphrase).toString()
                out.write(body.toByteArray(Charsets.UTF_8))
            }
            val ok = conn.responseCode in 200..299
            conn.disconnect()
            ok
        } catch (_: Exception) {
            false
        }
    }

    // endregion

    // region media handoff

    @JavascriptInterface
    fun openMedia(base64: String, mime: String, filename: String): Boolean {
        return try {
            val uri = writeToCache(base64, filename)
            val resolvedMime = mimeFromFilename(filename, mime)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, resolvedMime)
                putExtra(Intent.EXTRA_TITLE, filename)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                activity.startActivity(intent)
            } catch (_: Exception) {
                activity.startActivity(Intent.createChooser(intent, filename))
            }
            true
        } catch (_: Exception) {
            toast(activity.getString(R.string.thefeed_open_failed))
            false
        }
    }

    @JavascriptInterface
    fun shareMedia(base64: String, mime: String, filename: String): Boolean {
        return try {
            val uri = writeToCache(base64, filename)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeFromFilename(filename, mime)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activity.startActivity(Intent.createChooser(intent, filename))
            true
        } catch (_: Exception) {
            false
        }
    }

    @JavascriptInterface
    fun saveMedia(base64: String, mime: String, filename: String): Boolean {
        val bytes = try {
            Base64.decode(base64, Base64.DEFAULT)
        } catch (_: Exception) {
            toast(activity.getString(R.string.thefeed_save_failed))
            return false
        }
        val safe = sanitiseFilename(filename)
        return try {
            val resolver = activity.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, safe)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeFromFilename(safe, mime))
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val target = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (target == null) {
                toast(activity.getString(R.string.thefeed_save_failed))
                return false
            }
            try {
                resolver.openOutputStream(target).use { os ->
                    if (os == null) throw IllegalStateException("no output stream")
                    os.write(bytes)
                    os.flush()
                }
                resolver.update(
                    target,
                    ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                    null,
                    null
                )
            } catch (e: Exception) {
                try {
                    resolver.delete(target, null, null)
                } catch (_: Exception) {
                }
                throw e
            }
            toast(activity.getString(R.string.thefeed_saved_file, safe))
            true
        } catch (_: Exception) {
            toast(activity.getString(R.string.thefeed_save_failed))
            false
        }
    }

    private fun writeToCache(base64: String, filename: String): Uri {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val dir = File(activity.cacheDir, "shared").apply { mkdirs() }
        val out = File(dir, sanitiseFilename(filename))
        FileOutputStream(out).use { it.write(bytes) }
        // Same authority as the app's existing cache FileProvider (see AndroidManifest.xml).
        return FileProvider.getUriForFile(activity, activity.packageName + ".cache", out)
    }

    private fun sanitiseFilename(name: String): String {
        val cleaned = name.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_', '.')
        return if (cleaned.isEmpty()) "media" else cleaned
    }

    private fun sanitiseMime(m: String): String =
        if (m.matches(Regex("^[\\w./+-]+$"))) m else "application/octet-stream"

    private fun mimeFromFilename(name: String, fallback: String): String {
        val dot = name.lastIndexOf('.')
        if (dot < 0 || dot == name.length - 1) return sanitiseMime(fallback)
        val ext = name.substring(dot + 1).lowercase()
        return when (ext) {
            "apk" -> "application/vnd.android.package-archive"
            "pdf" -> "application/pdf"
            "zip" -> "application/zip"
            "mp3" -> "audio/mpeg"
            "ogg", "oga", "opus" -> "audio/ogg"
            "wav" -> "audio/wav"
            "m4a" -> "audio/mp4"
            "mp4", "m4v" -> "video/mp4"
            "webm" -> "video/webm"
            "mkv" -> "video/x-matroska"
            "mov" -> "video/quicktime"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "svg" -> "image/svg+xml"
            "txt" -> "text/plain"
            "html", "htm" -> "text/html"
            "json" -> "application/json"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            else -> "application/octet-stream"
        }
    }

    private fun toast(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(activity, message, Toast.LENGTH_LONG).show()
        }
    }

    // endregion
}

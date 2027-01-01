package com.v2ray.ang.core.thefeed

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.v2ray.ang.AppConfig
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentLinkedDeque
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

/**
 * Owns the bundled Thefeed client process (`libthefeed_client.so`) and talks to its loopback
 * web/API server. One engine stays alive for the lifetime of the app process; it is started
 * lazily on the first Thefeed operation.
 */
object ThefeedManager {
    internal const val OWNER_ENV = "PATTNG_THEFEED_OWNER"
    private const val BINARY_NAME = "libthefeed_client.so"
    private const val WORK_DIR = "thefeed"
    private const val PROFILES_FILE = "profiles.json"
    private const val READY_TIMEOUT_MS = 45_000L
    private const val READY_POLL_MS = 120L
    private const val EXIT_WAIT_MS = 2_000L
    private const val LOG_TAIL_LINES = 30
    private const val AUTH_USER = "thefeed"
    private const val API_TIMEOUT_SECONDS = 65L

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val gson = Gson()
    private val random = SecureRandom()
    private val startMutex = Mutex()
    private val session = AtomicReference<Handle?>(null)

    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(600, TimeUnit.MILLISECONDS)
        .readTimeout(1_500, TimeUnit.MILLISECONDS)
        .callTimeout(2_000, TimeUnit.MILLISECONDS)
        .build()

    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(API_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(API_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    data class Endpoint(
        val port: Int,
        val password: String,
        val dataDir: File,
    ) {
        val baseUrl: String get() = "http://${AppConfig.LOOPBACK}:$port"
        val loadedUrl: String get() = "$baseUrl/"
    }

    private class Handle(
        val endpoint: Endpoint,
        val process: Process,
    ) {
        @Volatile
        var ready: Boolean = false
        private val logTail = ConcurrentLinkedDeque<String>()

        fun addLog(line: String) {
            logTail.addLast(line)
            while (logTail.size > LOG_TAIL_LINES) logTail.pollFirst()
        }

        fun lastLog(): String? = logTail.peekLast()
    }

    fun binary(context: Context): File =
        File(context.applicationInfo.nativeLibraryDir, BINARY_NAME)

    fun dataDir(context: Context): File = File(context.applicationContext.filesDir, WORK_DIR)

    /**
     * Starts the engine if needed and returns its loopback endpoint. Safe to call from any
     * coroutine; concurrent callers share one startup.
     */
    suspend fun ensureStarted(context: Context): Endpoint = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        startMutex.withLock {
            val current = session.get()
            if (current != null) {
                if (current.process.isAlive && current.ready && probe(current.endpoint)) {
                    return@withLock current.endpoint
                }
                if (session.compareAndSet(current, null)) {
                    current.ready = false
                    endProcess(current.process)
                }
            }
            startLocked(appContext)
        }
    }

    private fun startLocked(context: Context): Endpoint {
        val binary = binary(context)
        if (!binary.isFile) {
            throw IOException("Thefeed engine binary is missing: ${binary.absolutePath}")
        }
        val dataDir = dataDir(context).apply { mkdirs() }
        reapStale(binary.absolutePath)
        seedIfNeeded(dataDir)

        val port = findFreePort()
        val password = randomPassword()
        val endpoint = Endpoint(port = port, password = password, dataDir = dataDir)
        val command = listOf(
            binary.absolutePath,
            "--data-dir", dataDir.absolutePath,
            "--port", port.toString(),
            "--host", AppConfig.LOOPBACK,
            "--password", password,
            "--open=false",
        )
        val builder = ProcessBuilder(command)
            .directory(dataDir)
            .redirectErrorStream(true)
        builder.environment().apply {
            put(OWNER_ENV, android.os.Process.myPid().toString())
            put("HOME", dataDir.absolutePath)
            put("TMPDIR", context.cacheDir.absolutePath)
        }

        val process = try {
            builder.start()
        } catch (e: IOException) {
            LogUtil.e(AppConfig.TAG, "Thefeed: failed to launch engine", e)
            throw IOException("Thefeed engine could not start: ${e.message}", e)
        }
        try {
            process.outputStream.close()
        } catch (_: IOException) {
        }

        val handle = Handle(endpoint, process)
        thread(name = "thefeed-output", isDaemon = true) { watch(handle) }

        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(READY_TIMEOUT_MS)
        while (System.nanoTime() < deadline) {
            if (!process.isAlive) break
            if (probe(endpoint) && process.isAlive) {
                handle.ready = true
                session.set(handle)
                LogUtil.i(AppConfig.TAG, "Thefeed: engine ready on ${endpoint.baseUrl}")
                return endpoint
            }
            try {
                Thread.sleep(READY_POLL_MS)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                break
            }
        }

        handle.ready = false
        val wasAlive = process.isAlive
        endProcess(process)
        val exit = if (wasAlive) "timeout" else runCatching { process.exitValue() }.getOrNull()
        val tail = handle.lastLog()
        val detail = if (tail.isNullOrBlank()) "" else ": $tail"
        val message = "Thefeed engine failed to start (exit=$exit)$detail"
        LogUtil.e(AppConfig.TAG, message)
        throw IOException(message)
    }

    private fun watch(handle: Handle) {
        try {
            handle.process.inputStream.bufferedReader().forEachLine { line ->
                handle.addLog(line)
                relay(line)
            }
        } catch (e: IOException) {
            LogUtil.d(AppConfig.TAG, "Thefeed: output closed: ${e.message}")
        }
        val exitCode = try {
            handle.process.waitFor()
        } catch (_: InterruptedException) {
            null
        }
        handle.ready = false
        if (session.compareAndSet(handle, null)) {
            LogUtil.e(AppConfig.TAG, "Thefeed: engine exited unexpectedly with code $exitCode")
        }
    }

    private fun relay(line: String) {
        val text = line.trim()
        if (text.isEmpty()) return
        val message = "[thefeed] $text"
        val lower = text.lowercase()
        when {
            "error" in lower || "failed" in lower || text.startsWith("panic") || text.startsWith("fatal") ->
                LogUtil.e(AppConfig.TAG, message)

            "warn" in lower -> LogUtil.w(AppConfig.TAG, message)
            else -> LogUtil.i(AppConfig.TAG, message)
        }
    }

    private fun seedIfNeeded(dataDir: File) {
        val target = File(dataDir, PROFILES_FILE)
        if (target.exists()) return
        val json = gson.toJson(ThefeedSeed.create())
        val tmp = File(dataDir, "$PROFILES_FILE.tmp")
        tmp.writeText(json, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
        LogUtil.i(AppConfig.TAG, "Thefeed: seeded default profiles")
    }

    private fun findFreePort(): Int = try {
        ServerSocket().use { socket ->
            socket.reuseAddress = true
            socket.bind(InetSocketAddress(AppConfig.LOOPBACK, 0))
            socket.localPort
        }
    } catch (e: IOException) {
        throw IOException("Thefeed could not find a loopback port: ${e.message}", e)
    }

    private fun randomPassword(): String {
        val bytes = ByteArray(18)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun probe(endpoint: Endpoint): Boolean = try {
        val request = Request.Builder()
            .url("${endpoint.baseUrl}/api/profiles")
            .header("Authorization", Credentials.basic(AUTH_USER, endpoint.password))
            .get()
            .build()
        probeClient.newCall(request).execute().use { response -> response.code == 200 }
    } catch (_: Exception) {
        false
    }

    private fun execute(endpoint: Endpoint, path: String, bodyJson: String? = null): String {
        val builder = Request.Builder()
            .url(endpoint.baseUrl + path)
            .header("Authorization", Credentials.basic(AUTH_USER, endpoint.password))
        if (bodyJson != null) {
            builder.post(bodyJson.toRequestBody(JSON_MEDIA))
        } else {
            builder.get()
        }
        apiClient.newCall(builder.build()).execute().use { response ->
            val text = response.body.string()
            if (!response.isSuccessful) {
                val detail = text.trim().take(300).ifEmpty { "HTTP ${response.code}" }
                throw IOException(detail)
            }
            return text
        }
    }

    private suspend fun <T> withEndpoint(context: Context, block: (Endpoint) -> T): T {
        val endpoint = ensureStarted(context)
        return withContext(Dispatchers.IO) { block(endpoint) }
    }

    suspend fun loadProfiles(context: Context): ThefeedProfileList = withEndpoint(context) { endpoint ->
        parseProfileList(execute(endpoint, "/api/profiles"))
    }

    suspend fun createProfile(
        context: Context,
        profile: ThefeedProfile,
        skipCheck: Boolean = true,
    ): ThefeedProfileList = mutateProfile(context, "create", profile, skipCheck)

    suspend fun updateProfile(
        context: Context,
        profile: ThefeedProfile,
        skipCheck: Boolean = true,
    ): ThefeedProfileList = mutateProfile(context, "update", profile, skipCheck)

    private suspend fun mutateProfile(
        context: Context,
        action: String,
        profile: ThefeedProfile,
        skipCheck: Boolean,
    ): ThefeedProfileList = withEndpoint(context) { endpoint ->
        val payload = JsonObject().apply {
            addProperty("action", action)
            add("profile", gson.toJsonTree(profile, ThefeedProfile::class.java))
            addProperty("skipCheck", skipCheck)
        }
        val response = parseSaveResponse(execute(endpoint, "/api/profiles", gson.toJson(payload)))
        response.profiles ?: throw IOException("Thefeed returned no profiles")
    }

    suspend fun deleteProfile(
        context: Context,
        profileId: String,
        skipCheck: Boolean = true,
    ): ThefeedProfileList = withEndpoint(context) { endpoint ->
        val payload = JsonObject().apply {
            addProperty("action", "delete")
            add("profile", JsonObject().apply { addProperty("id", profileId) })
            addProperty("skipCheck", skipCheck)
        }
        val response = parseSaveResponse(execute(endpoint, "/api/profiles", gson.toJson(payload)))
        response.profiles ?: throw IOException("Thefeed returned no profiles")
    }

    suspend fun switchProfile(
        context: Context,
        profileId: String,
        skipCheck: Boolean = true,
    ) = withEndpoint(context) { endpoint ->
        val payload = JsonObject().apply {
            addProperty("id", profileId)
            addProperty("skipCheck", skipCheck)
        }
        execute(endpoint, "/api/profiles/switch", gson.toJson(payload))
    }

    suspend fun addResolversToBank(
        context: Context,
        resolvers: List<String>,
    ): ThefeedBankAddResponse {
        if (resolvers.isEmpty()) return ThefeedBankAddResponse(ok = true)
        return withEndpoint(context) { endpoint ->
            val payload = JsonObject().apply {
                add("resolvers", gson.toJsonTree(resolvers))
            }
            val response = parse(execute(endpoint, "/api/resolvers/bank", gson.toJson(payload)), ThefeedBankAddResponse::class.java)
                ?: throw IOException("Thefeed returned an empty resolver bank response")
            response
        }
    }

    private fun parseProfileList(text: String): ThefeedProfileList =
        parse(text, ThefeedProfileList::class.java) ?: ThefeedProfileList()

    private fun parseSaveResponse(text: String): ThefeedSaveResponse =
        parse(text, ThefeedSaveResponse::class.java) ?: ThefeedSaveResponse()

    private fun <T> parse(text: String, type: Class<T>): T? = try {
        gson.fromJson(text, type)
    } catch (e: Exception) {
        throw IOException("Thefeed returned an invalid response: ${e.message}", e)
    }

    private fun endProcess(process: Process, waitMs: Long = EXIT_WAIT_MS) {
        try {
            process.destroy()
            if (process.waitFor(waitMs, TimeUnit.MILLISECONDS)) return
            process.destroyForcibly()
            process.waitFor(waitMs, TimeUnit.MILLISECONDS)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            process.destroyForcibly()
        }
    }

    // region stale process cleanup and testing hooks

    internal class EngineProcess(
        val pid: Int,
        val argv: List<String>,
        val ownerAlive: Boolean?,
    )

    internal fun engineProcesses(binaryPath: String, procDir: File = File("/proc")): List<EngineProcess> {
        val entries = procDir.listFiles() ?: return emptyList()
        return entries.mapNotNull { entry ->
            val pid = entry.name.toIntOrNull() ?: return@mapNotNull null
            val argv = readNulSeparated(File(entry, "cmdline")) ?: return@mapNotNull null
            if (argv.firstOrNull() != binaryPath) return@mapNotNull null
            val environ = readNulSeparated(File(entry, "environ"))
            val ownerAlive = ownerPid(environ)?.let { File(procDir, it.toString()).isDirectory }
            EngineProcess(pid, argv, ownerAlive)
        }
    }

    internal fun ownerPid(environ: List<String>?): Int? =
        environ?.firstOrNull { it.startsWith("$OWNER_ENV=") }?.substringAfter('=')?.toIntOrNull()

    private fun reapStale(binaryPath: String) {
        val stale = engineProcesses(binaryPath).filter { it.ownerAlive == false }
        if (stale.isEmpty()) return
        for (process in stale) {
            LogUtil.w(AppConfig.TAG, "Thefeed: killing leftover engine process, pid=${process.pid}")
            android.os.Process.killProcess(process.pid)
        }
        val deadline = System.currentTimeMillis() + 1_000L
        while (System.currentTimeMillis() < deadline) {
            if (stale.none { File("/proc/${it.pid}").isDirectory }) return
            try {
                Thread.sleep(50)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                return
            }
        }
    }

    private fun readNulSeparated(file: File): List<String>? = try {
        val text = file.readBytes().toString(Charsets.UTF_8)
        text.split('\u0000').let { words -> if (words.last().isEmpty()) words.dropLast(1) else words }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }

    /** Stops the running engine; the next operation starts a fresh one. */
    fun stop() {
        val current = session.getAndSet(null) ?: return
        current.ready = false
        endProcess(current.process)
    }

    // endregion
}

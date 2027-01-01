package dev.cluvex.zedsecure.desktop.core

import dev.cluvex.zedsecure.core.LogBus
import dev.cluvex.zedsecure.core.ThefeedStatus
import dev.cluvex.zedsecure.core.ThefeedTools
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * Runs CatNG's bundled Thefeed client (`thefeed-client`) on the desktop. The engine serves its
 * feed reader/messenger web UI on loopback, exactly like the Android app's bundled library build;
 * the desktop UI opens that page in the system browser.
 */
class DesktopThefeed(
    private val workDir: File,
) : ThefeedTools {
    private val _status = MutableStateFlow(ThefeedStatus())
    override val status: StateFlow<ThefeedStatus> = _status.asStateFlow()

    @Volatile private var process: Process? = null
    @Volatile private var currentPort: Int = 0

    init {
        runtimeShutdownHook()
    }

    private fun runtimeShutdownHook() {
        runCatching { Runtime.getRuntime().addShutdownHook(Thread({ stop() }, "thefeed-stop")) }
    }

    private fun binary(): File? {
        val binDir = File(workDir, "bin").apply { mkdirs() }
        return BundledBinary.extract(binDir, "thefeed-client", "thefeed-client.exe")
    }

    override val supported: Boolean
        get() = binary() != null

    private fun dataDir(): File = File(workDir, "thefeed-data").apply { mkdirs() }

    @Synchronized
    override fun start(): Result<String> {
        val existing = process
        if (existing != null && existing.isAlive && _status.value.running && currentPort > 0) {
            return Result.success("http://127.0.0.1:$currentPort/")
        }
        val bin = binary() ?: return Result.failure(IllegalStateException("Thefeed is not bundled with this build"))
        val dataDir = dataDir()
        seedProfiles(dataDir)
        val port = try {
            ServerSocket().use { socket ->
                socket.reuseAddress = true
                socket.bind(InetSocketAddress("127.0.0.1", 0))
                socket.localPort
            }
        } catch (e: Exception) {
            return Result.failure(IllegalStateException("Thefeed could not find a loopback port: ${e.message}"))
        }
        _status.value = ThefeedStatus(starting = true, url = "", dataDir = dataDir.absolutePath)
        val command = listOf(
            bin.absolutePath,
            "--data-dir", dataDir.absolutePath,
            "--port", port.toString(),
            "--host", "127.0.0.1",
            "--password", "",
            "--open=false",
        )
        val started = try {
            val builder = ProcessBuilder(command).directory(dataDir).redirectErrorStream(true)
            builder.environment()["HOME"] = dataDir.absolutePath
            val proc = builder.start()
            runCatching { proc.outputStream.close() }
            proc
        } catch (e: Exception) {
            val message = "Thefeed engine could not start: ${e.message}"
            LogBus.append("E/Thefeed $message")
            _status.value = ThefeedStatus(lastError = message, dataDir = dataDir.absolutePath)
            return Result.failure(IllegalStateException(message))
        }
        process = started
        currentPort = port
        Thread {
            runCatching {
                started.inputStream.bufferedReader().forEachLine { line ->
                    val text = line.trim()
                    if (text.isEmpty()) return@forEachLine
                    val lower = text.lowercase()
                    val level = when {
                        "error" in lower || "failed" in lower || text.startsWith("panic") || text.startsWith("fatal") -> "E"
                        "warn" in lower -> "W"
                        else -> "I"
                    }
                    LogBus.append("$level/Thefeed $text")
                }
            }
            val code = runCatching { started.waitFor() }.getOrDefault(-1)
            if (process === started) {
                process = null
                currentPort = 0
                _status.value = ThefeedStatus(
                    lastError = if (_status.value.starting) "Thefeed engine stopped (code $code)" else _status.value.lastError,
                    dataDir = dataDir.absolutePath,
                )
                LogBus.append("I/Thefeed engine stopped (exit $code)")
            }
        }.apply { isDaemon = true; name = "thefeed-output" }.start()

        val url = "http://127.0.0.1:$port/"
        val deadline = System.currentTimeMillis() + READY_TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            if (!started.isAlive) break
            if (probe(port) && started.isAlive) {
                _status.value = ThefeedStatus(running = true, url = url, dataDir = dataDir.absolutePath)
                LogBus.append("I/Thefeed engine ready on $url")
                return Result.success(url)
            }
            try {
                Thread.sleep(150)
            } catch (e: InterruptedException) {
                break
            }
        }
        val message = if (started.isAlive) "Thefeed engine did not become ready in time" else "Thefeed engine stopped before it was ready"
        stop()
        LogBus.append("E/Thefeed $message")
        _status.value = ThefeedStatus(lastError = message, dataDir = dataDir.absolutePath)
        return Result.failure(IllegalStateException(message))
    }

    @Synchronized
    override fun stop() {
        val running = process
        process = null
        currentPort = 0
        running?.let { proc ->
            runCatching {
                proc.destroy()
                if (!proc.waitFor(2, TimeUnit.SECONDS)) {
                    proc.destroyForcibly()
                    proc.waitFor(2, TimeUnit.SECONDS)
                }
            }
        }
        if (_status.value.running || _status.value.starting) {
            _status.value = ThefeedStatus(dataDir = dataDir().absolutePath)
        }
    }

    private fun probe(port: Int): Boolean = runCatching {
        val connection = URL("http://127.0.0.1:$port/api/profiles").openConnection() as HttpURLConnection
        connection.connectTimeout = 600
        connection.readTimeout = 1500
        connection.requestMethod = "GET"
        connection.connect()
        val code = connection.responseCode
        connection.disconnect()
        code in 200..399
    }.getOrDefault(false)

    private fun seedProfiles(dataDir: File) {
        val target = File(dataDir, "profiles.json")
        if (target.exists()) return
        val resource = "/thefeed/profiles.json"
        val stream = javaClass.getResourceAsStream(resource) ?: return
        stream.use { input ->
            val tmp = File(dataDir, "profiles.json.tmp")
            tmp.outputStream().use { output -> input.copyTo(output) }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
        LogBus.append("I/Thefeed seeded default profiles")
    }

    companion object {
        private const val READY_TIMEOUT_MS = 45_000L
    }
}

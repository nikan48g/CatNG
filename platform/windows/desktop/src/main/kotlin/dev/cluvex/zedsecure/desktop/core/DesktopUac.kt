package dev.cluvex.zedsecure.desktop.core

import com.uacspoofer.mobile.engine.direct.DirectNative
import com.uacspoofer.mobile.engine.pow.AetherNative
import dev.cluvex.zedsecure.core.LogBus
import dev.cluvex.zedsecure.domain.config.LocalPorts
import dev.cluvex.zedsecure.domain.config.UacProfile
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

internal object UacResources {
    fun extract(path: String, dest: File): File? {
        if (dest.isFile && dest.length() > 0) {
            dest.setExecutable(true)
            return dest
        }
        val stream = UacResources::class.java.getResourceAsStream(path) ?: return null
        dest.parentFile?.mkdirs()
        stream.use { input -> dest.outputStream().use { output -> input.copyTo(output) } }
        dest.setExecutable(true)
        return dest
    }

    fun text(path: String): String? =
        runCatching { UacResources::class.java.getResourceAsStream(path)?.bufferedReader()?.use { it.readText() } }.getOrNull()

    fun buckets(profiles: List<String>, engine: String): String =
        profiles.joinToString(",") { "\"$it\"" }.let { "[$it]" }

    val SNI_CANDIDATES = listOf(
        "chatgpt.com", "www.chatgpt.com", "chat.openai.com", "ws.chatgpt.com", "openai.com",
        "cloudflare.com", "www.cloudflare.com", "dash.cloudflare.com", "one.one.one.one",
        "github.com", "api.github.com", "raw.githubusercontent.com", "speedtest.net",
        "hcaptcha.com", "www.hcaptcha.com", "cloudflareinsights.com", "npmjs.com",
        "sourceforge.net", "sciencedirect.com", "researchgate.net", "elsevier.com",
        "scopus.com", "tandfonline.com", "chess.com", "grok.com", "yahoo.com",
        "vercel.com", "cloudflare-ech.com", "consumer-masque.cloudflareclient.com",
    )
}

/** Extracts the UAC patched Xray binary (`uac-xray.exe`) with its companion `libcronet.dll`. */
object UacXrayBinary {
    fun extract(workDir: File): File? =
        BundledBinary.extract(workDir, "uac-xray", "uac-xray.exe", listOf("libcronet.dll"))
}

/** UAC Tor: the patched Tor browser bundle client with WebTunnel/obfs4 bridges. */
class DesktopUacTor(
    private val profile: UacProfile,
    private val workDir: File,
    val socksPort: Int = LocalPorts.UAC_TOR,
) {
    @Volatile private var process: Process? = null
    @Volatile var lastError: String? = null
        private set
    private val normalized = profile.normalized()

    fun start(onProgress: (Int) -> Unit = {}, waitSec: Long = 240L): Result<Unit> {
        val home = File(workDir, "uac-tor").apply { mkdirs() }
        val tor = UacResources.extract("/bin/windows/uac/uac-tor.exe", File(home, "uac-tor.exe"))
            ?: return Result.failure(IllegalStateException("UAC Tor is not bundled with this build"))
        val pt = UacResources.extract("/bin/windows/uac/uac-pt.exe", File(home, "uac-pt.exe"))
        val torTree = BundledTree.extract(File(workDir, "tor"), "tor")
        val dataDir = File(home, "data").apply { mkdirs() }
        val cacheDir = File(home, "cache").apply { mkdirs() }
        val geoip = torTree?.let { File(it, "geoip").takeIf { f -> f.isFile } }
        val geoip6 = torTree?.let { File(it, "geoip6").takeIf { f -> f.isFile } }
        val bridges = selectBridges()
        val torrc = File(home, "torrc").apply {
            writeText(buildTorrc(home, dataDir, geoip, geoip6, pt, bridges))
        }
        val args = listOf(
            tor.absolutePath,
            "-f", torrc.absolutePath,
            "--RunAsDaemon", "0",
            "--ignore-missing-torrc",
            "--DataDirectory", dataDir.absolutePath,
            "--CacheDirectory", cacheDir.absolutePath,
            "--TruncateLogFile", "1",
        )
        val started = try {
            ProcessBuilder(args).directory(home).redirectErrorStream(true).start()
        } catch (e: Exception) {
            val message = e.message ?: "UAC Tor did not start"
            lastError = message
            return Result.failure(IllegalStateException(message))
        }
        runCatching { started.outputStream.close() }
        process = started
        val bootstrapped = AtomicBoolean(false)
        val settled = CountDownLatch(1)
        val lastLine = StringBuilder()
        Thread {
            runCatching {
                started.inputStream.bufferedReader().forEachLine { line ->
                    if (line.isBlank()) return@forEachLine
                    LogBus.append("I/UacTor ${line.trim()}")
                    if (" [err] " in line || " [warn] " in line) lastLine.setLength(0).also { lastLine.append(line.trim()) }
                    val pct = BOOTSTRAP.find(line)?.groupValues?.get(1)?.toIntOrNull() ?: return@forEachLine
                    runCatching { onProgress(pct) }
                    if (pct >= 100 && bootstrapped.compareAndSet(false, true)) settled.countDown()
                }
            }
            settled.countDown()
        }.apply { isDaemon = true; name = "uac-tor-output" }.start()

        settled.await(waitSec, TimeUnit.SECONDS)
        if (bootstrapped.get() && process === started && started.isAlive) return Result.success(Unit)
        val reason = when {
            started.isAlive -> "UAC Tor did not finish connecting in $waitSec seconds"
            lastLine.isNotBlank() -> "UAC Tor exited before connecting: ${lastLine.toString().take(240)}"
            else -> "UAC Tor exited before connecting"
        }
        lastError = reason
        LogBus.append("E/UacTor $reason")
        stop()
        return Result.failure(IllegalStateException(reason))
    }

    fun stop() {
        val running = process ?: return
        process = null
        XrayCore.stopProcess(running, 2_000)
    }

    private fun selectBridges(): List<String> {
        val custom = normalized.torBridges.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val transport = normalized.torTransport
        val bundled = buildList {
            if (transport == "auto" || transport == "webtunnel") {
                UacResources.text("/bin/windows/uac/bridges-webtunnel.txt").orEmpty()
                    .lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.forEach { add(it.removePrefix("Bridge ").trim()) }
            }
            if (transport == "auto" || transport == "obfs4") {
                UacResources.text("/bin/windows/uac/bridges-obfs4.txt").orEmpty()
                    .lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.forEach { add(it.removePrefix("Bridge ").trim()) }
            }
        }
        return (custom + bundled).map { it.removePrefix("Bridge ").trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
    }

    private fun buildTorrc(home: File, dataDir: File, geoip: File?, geoip6: File?, pt: File?, bridges: List<String>): String {
        val dataDir = File(home, "data").apply { mkdirs() }
        return buildString {
            appendLine("DataDirectory ${dataDir.absolutePath}")
            appendLine("RunAsDaemon 0")
            appendLine("ClientOnly 1")
            appendLine("AvoidDiskWrites 0")
            if (geoip != null) appendLine("GeoIPFile ${geoip.absolutePath}")
            if (geoip6 != null) appendLine("GeoIPv6File ${geoip6.absolutePath}")
            appendLine("SocksPort 127.0.0.1:$socksPort")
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
            if (normalized.torExitCountry.isNotBlank()) {
                appendLine("ExitNodes {${normalized.torExitCountry}}")
                appendLine("StrictNodes 0")
            }
            if (bridges.isNotEmpty()) {
                appendLine("UseBridges 1")
                appendLine("UpdateBridgesFromAuthority 0")
                appendLine("AssumeReachable 1")
                appendLine("ClientUseIPv6 0")
                if (pt != null) {
                    appendLine(
                        "ClientTransportPlugin webtunnel,snowflake,obfs4 exec ${pt.absolutePath} " +
                            "-frag=auto -fraglen=5 -fragdelay=0",
                    )
                }
                bridges.forEach { line -> appendLine("Bridge $line") }
            }
        }
    }

    companion object {
        private val BOOTSTRAP = Regex("""Bootstrapped (\d{1,3})%""")
    }
}

/** UAC PoW: Aether's MASQUE/WireGuard tunnel with the proof-of-work gateway, in-process via JNI. */
class DesktopUacPow(
    private val profile: UacProfile,
    private val workDir: File,
    private val firstPort: Int = LocalPorts.UAC_POW,
    private val lastPort: Int = LocalPorts.UAC_POW_MAX,
) {
    @Volatile var lastError: String? = null
        private set
    @Volatile private var running = false
    private val normalized = profile.normalized()
    val isRunning: Boolean get() = running && AetherNative.isLoaded() && runCatching { AetherNative.nativeIsRunning() }.getOrDefault(false)

    fun start(readyTimeoutMs: Long = READY_TIMEOUT_MS): Int {
        val bin = File(workDir, "uac-native").apply { mkdirs() }
        for (name in listOf("aether.dll", "aether_jni.dll", "Direct.dll", "direct_jni.dll")) {
            if (UacResources.extract("/bin/windows/uac/$name", File(bin, name)) == null) {
                return fail("UAC PoW native libraries are not bundled with this build")
            }
        }
        AetherNative.load(bin)?.let { return fail("UAC PoW could not load: $it") }
        val port = (firstPort..lastPort).firstOrNull { !inUse(it) } ?: return fail("no free local port near $firstPort")
        val dir = File(workDir, "uac-pow").apply { mkdirs() }
        val config = powConfig(dir, port)
        LogBus.append("I/UacPow starting (protocol ${normalized.powProtocol}, ${normalized.powMasqueTransport}, scan ${normalized.powScanMode})")
        val prep = runCatching { AetherNative.nativePrepare(config) }.getOrElse { return fail("UAC PoW prepare failed: ${it.message}") }
        if (prep != 0) {
            val err = runCatching { AetherNative.nativeLastError() }.getOrNull()
            return fail("UAC PoW prepare failed: ${err?.takeIf { s -> s.isNotBlank() } ?: "code $prep"}")
        }
        val started = runCatching { AetherNative.nativeStartProxy(config) }.getOrElse { return fail("UAC PoW start failed: ${it.message}") }
        if (started != 0) {
            val err = runCatching { AetherNative.nativeLastError() }.getOrNull()
            return fail("UAC PoW start failed: ${err?.takeIf { s -> s.isNotBlank() } ?: "code $started"}")
        }
        running = true
        return awaitReady(port, readyTimeoutMs) ?: run {
            stop()
            fail(lastError ?: "UAC PoW did not open its SOCKS port")
        }
    }

    private fun awaitReady(port: Int, timeoutMs: Long): Int? {
        val deadline = System.currentTimeMillis() + timeoutMs
        var lastLog = ""
        while (System.currentTimeMillis() < deadline) {
            val current = runCatching { AetherNative.nativeLastLog() }.getOrDefault("")
            if (current.length > lastLog.length) {
                current.substring(lastLog.length).lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach {
                    LogBus.append("I/UacPow $it")
                }
                lastLog = current
            }
            if (runCatching { AetherNative.nativeIsReady() }.getOrDefault(false) && socksAnswers(port)) {
                LogBus.append("I/UacPow SOCKS ready on 127.0.0.1:$port")
                return port
            }
            if (!runCatching { AetherNative.nativeIsRunning() }.getOrDefault(false)) {
                val err = runCatching { AetherNative.nativeLastError() }.getOrNull().orEmpty()
                lastError = err.ifBlank { "UAC PoW stopped before opening its SOCKS port" }
                return null
            }
            try {
                Thread.sleep(400)
            } catch (e: InterruptedException) {
                lastError = "UAC PoW start was cancelled"
                return null
            }
        }
        val err = runCatching { AetherNative.nativeLastError() }.getOrNull().orEmpty()
        lastError = err.ifBlank { "UAC PoW did not open its SOCKS port within ${timeoutMs / 1000}s" }
        return null
    }

    fun stop() {
        if (!AetherNative.isLoaded()) return
        running = false
        runCatching { AetherNative.nativeSetIdle(false) }
        runCatching { AetherNative.nativeStop() }
        runCatching { AetherNative.nativeDetach() }
    }

    private fun powConfig(dir: File, port: Int): String = buildJsonObject {
        put("config_path", File(dir, "identity.toml").absolutePath)
        put("wireguard_config_path", File(dir, "wireguard.toml").absolutePath)
        put("protocol", normalized.powProtocol)
        put("listen", "127.0.0.1:$port")
        put("masque_transport", normalized.powMasqueTransport)
        put("scan_mode", normalized.powScanMode)
        put("ip_scan", "v4")
        put("endpoint_discovery", "fresh")
        put("endpoint_cache_path", File(dir, "masque-cache.json").absolutePath)
        put("api_camo", "auto")
        put("log_level", "info")
        put("perf_profile", "high")
        put("h2_fragmentation", normalized.powH2Fragment)
        put("tls_curve_preset", "chrome")
        put("retry_obfuscation_profiles", true)
        put("gateway", false)
        put("pow_h2_candidates", JsonArray(UacResources.SNI_CANDIDATES.map { JsonPrimitive(it) }))
    }.toString()

    private fun fail(reason: String): Int {
        lastError = reason
        LogBus.append("E/UacPow $reason")
        return -1
    }

    private fun inUse(port: Int): Boolean = try {
        ServerSocket().use { it.reuseAddress = true; it.bind(InetSocketAddress("127.0.0.1", port)); false }
    } catch (e: Exception) {
        true
    }

    private fun socksAnswers(port: Int): Boolean = try {
        Socket().use { socket ->
            socket.connect(InetSocketAddress("127.0.0.1", port), 400)
            socket.soTimeout = 600
            socket.getOutputStream().write(byteArrayOf(0x05, 0x01, 0x00))
            socket.getOutputStream().flush()
            val reply = ByteArray(2)
            socket.getInputStream().read(reply) == 2 && reply[0] == 0x05.toByte()
        }
    } catch (e: Exception) {
        false
    }

    companion object {
        private const val READY_TIMEOUT_MS = 150_000L
    }
}

/** UAC Direct: MASQUE over HTTP/2 or HTTP/3-STUN, in-process via JNI. */
class DesktopUacDirect(
    private val profile: UacProfile,
    private val workDir: File,
    private val firstPort: Int = LocalPorts.UAC_DIRECT,
    private val lastPort: Int = LocalPorts.UAC_DIRECT_MAX,
) {
    @Volatile var lastError: String? = null
        private set
    @Volatile private var running = false
    private val normalized = profile.normalized()
    val isRunning: Boolean get() = running && DirectNative.isLoaded() && runCatching { DirectNative.nativeIsRunning() }.getOrDefault(false)

    fun start(readyTimeoutMs: Long = READY_TIMEOUT_MS): Int {
        val bin = File(workDir, "uac-native").apply { mkdirs() }
        for (name in listOf("Direct.dll", "direct_jni.dll")) {
            if (UacResources.extract("/bin/windows/uac/$name", File(bin, name)) == null) {
                return fail("UAC Direct native libraries are not bundled with this build")
            }
        }
        DirectNative.load(bin)?.let { return fail("UAC Direct could not load: $it") }
        val port = (firstPort..lastPort).firstOrNull { !inUse(it) } ?: return fail("no free local port near $firstPort")
        val dir = File(workDir, "uac-direct").apply { mkdirs() }
        val config = directConfig(dir, port)
        LogBus.append("I/UacDirect starting (${normalized.directTransport}, scan ${normalized.directScanMode})")
        val started = runCatching { DirectNative.nativeStart(config) }.getOrElse { return fail("UAC Direct start failed: ${it.message}") }
        if (started != 0) {
            val err = runCatching { DirectNative.nativeLastError() }.getOrNull().orEmpty()
            return fail("UAC Direct start failed: ${err.ifBlank { "code $started" }}")
        }
        running = true
        return awaitReady(port, readyTimeoutMs) ?: run {
            stop()
            fail(lastError ?: "UAC Direct did not open its SOCKS port")
        }
    }

    private fun awaitReady(port: Int, timeoutMs: Long): Int? {
        val deadline = System.currentTimeMillis() + timeoutMs
        var lastLog = ""
        while (System.currentTimeMillis() < deadline) {
            val current = runCatching { DirectNative.nativeLastLog() }.getOrDefault("")
            if (current.length > lastLog.length) {
                current.substring(lastLog.length).lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach {
                    LogBus.append("I/UacDirect $it")
                }
                lastLog = current
            }
            if (runCatching { DirectNative.nativeIsReady() }.getOrDefault(false) && socksAnswers(port)) {
                LogBus.append("I/UacDirect SOCKS ready on 127.0.0.1:$port")
                return port
            }
            if (!runCatching { DirectNative.nativeIsRunning() }.getOrDefault(false)) {
                val err = runCatching { DirectNative.nativeLastError() }.getOrNull().orEmpty()
                lastError = err.ifBlank { "UAC Direct stopped before opening its SOCKS port" }
                return null
            }
            try {
                Thread.sleep(400)
            } catch (e: InterruptedException) {
                lastError = "UAC Direct start was cancelled"
                return null
            }
        }
        val err = runCatching { DirectNative.nativeLastError() }.getOrNull().orEmpty()
        lastError = err.ifBlank { "UAC Direct did not open its SOCKS port within ${timeoutMs / 1000}s" }
        return null
    }

    fun stop() {
        if (!DirectNative.isLoaded()) return
        running = false
        runCatching { DirectNative.nativeSetIdle(false) }
        runCatching { DirectNative.nativeStop() }
        runCatching { DirectNative.nativeDetach() }
    }

    private fun directConfig(dir: File, port: Int): String = buildJsonObject {
        put("config_path", File(dir, "carrier.toml").absolutePath)
        put("wireguard_config_path", File(dir, "wireguard.toml").absolutePath)
        put("protocol", "masque")
        put("listen", "127.0.0.1:$port")
        put("masque_transport", normalized.directTransport)
        put("scan_mode", normalized.directScanMode)
        put("ip_scan", "v4")
        put("endpoint_discovery", "fresh")
        put("api_camo", "auto")
        put("log_level", "info")
        put("h2_fragmentation", true)
        put("tls_curve_preset", "chrome")
        put("perf_profile", "high")
        put("h2_large_windows", true)
        put("h2_socket_tuning", true)
        put("direct_h2_sni", "auto")
        put("pow_h2_candidates", JsonArray(UacResources.SNI_CANDIDATES.map { JsonPrimitive(it) }))
    }.toString()

    private fun fail(reason: String): Int {
        lastError = reason
        LogBus.append("E/UacDirect $reason")
        return -1
    }

    private fun inUse(port: Int): Boolean = try {
        ServerSocket().use { it.reuseAddress = true; it.bind(InetSocketAddress("127.0.0.1", port)); false }
    } catch (e: Exception) {
        true
    }

    private fun socksAnswers(port: Int): Boolean = try {
        Socket().use { socket ->
            socket.connect(InetSocketAddress("127.0.0.1", port), 400)
            socket.soTimeout = 600
            socket.getOutputStream().write(byteArrayOf(0x05, 0x01, 0x00))
            socket.getOutputStream().flush()
            val reply = ByteArray(2)
            socket.getInputStream().read(reply) == 2 && reply[0] == 0x05.toByte()
        }
    } catch (e: Exception) {
        false
    }

    companion object {
        private const val READY_TIMEOUT_MS = 150_000L
    }
}

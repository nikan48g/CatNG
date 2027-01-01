package dev.cluvex.zedsecure.desktop.core

import dev.cluvex.zedsecure.core.LogBus
import dev.cluvex.zedsecure.domain.config.CatDnsProfile
import dev.cluvex.zedsecure.domain.config.LocalPorts
import java.io.File
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.TimeUnit

/**
 * Runs CatNG's four DNS tunnel engines on the desktop: MasterDNS, StormDNS, CottenDNS and Soar.
 * Each engine listens on a free loopback port and speaks SOCKS5, like the Android app's bundled
 * client libraries. The configuration files are rendered by [CatDnsProfile], the same renderer
 * shapes the Android app writes.
 */
class DesktopCatDns(
    private val profile: CatDnsProfile,
    private val workDir: File,
    private val firstPort: Int = LocalPorts.MASTER_DNS,
    private val lastPort: Int = LocalPorts.MASTER_DNS_MAX,
) {
    @Volatile private var process: Process? = null
    @Volatile var lastError: String? = null
        private set
    @Volatile private var fatal = false

    private val normalized = profile.normalized()
    private val engine = normalized.engineTitle
    val isRunning: Boolean get() = process?.isAlive == true

    fun resolverHosts(): List<String> {
        val entries = normalized.resolverList.ifEmpty { CatDnsProfile.DEFAULT_RESOLVERS }
        return entries.mapNotNull { entry ->
            val text = entry.trim()
            if (text.isEmpty()) return@mapNotNull null
            val host = when {
                text.startsWith("[") -> text.substringAfter('[').substringBefore(']')
                text.contains('/') -> text.substringBefore('/').substringBefore(':')
                text.count { it == ':' } == 1 -> text.substringBefore(':')
                else -> text
            }
            host.takeIf { it.isNotBlank() && !it.any(Char::isWhitespace) }
        }.distinct()
    }

    fun start(readyTimeoutMs: Long = READY_TIMEOUT_MS): Int {
        normalized.problem?.let { return fail(it) }
        val bin = binary() ?: return fail("$engine is not bundled with this build")
        val port = (firstPort..lastPort).firstOrNull { !inUse(it) }
            ?: return fail("no free local port near $firstPort")
        val dir = File(workDir, "catdns-${normalized.engineId}").apply { mkdirs() }
        return try {
            val config = File(dir, normalized.configFileName())
            val resolvers = File(dir, normalized.resolversFileName())
            if (normalized.isSoar) {
                config.writeText(normalized.renderSoarJson(port, File(dir, SOAR_CACHE_FILE).absolutePath))
            } else {
                config.writeText(normalized.renderToml(port))
                resolvers.writeText(normalized.renderResolvers())
            }
            val command = if (normalized.isSoar) {
                listOf(bin.absolutePath, "--config", config.absolutePath)
            } else {
                listOf(bin.absolutePath, "-config", config.absolutePath, "-resolvers", resolvers.absolutePath)
            }
            val builder = ProcessBuilder(command)
                .directory(dir)
                .redirectErrorStream(true)
            builder.environment()["HOME"] = dir.absolutePath
            builder.environment()["TMPDIR"] = dir.absolutePath
            val proc = builder.start()
            runCatching { proc.outputStream.close() }
            process = proc
            Thread {
                runCatching {
                    proc.inputStream.bufferedReader().forEachLine { raw ->
                        val line = raw.trim()
                        if (line.isEmpty()) return@forEachLine
                        LogBus.append("I/CatDns[$engine] $line")
                        if (ERROR_WORDS.any { line.contains(it, ignoreCase = true) }) lastError = line.take(200)
                        if (FATAL_WORDS.any { line.contains(it, ignoreCase = true) }) fatal = true
                    }
                }
            }.apply { isDaemon = true; name = "catdns-${normalized.engineId}-output" }.start()
            if (!awaitReady(proc, port, readyTimeoutMs)) {
                val reason = lastError ?: if (proc.isAlive) "no session within ${readyTimeoutMs / 1000}s" else "the client stopped"
                stop()
                return fail(reason)
            }
            LogBus.append("I/CatDns $engine SOCKS ready on 127.0.0.1:$port")
            port
        } catch (e: Exception) {
            stop()
            fail(e.message ?: e.toString())
        }
    }

    fun stop() {
        val running = process ?: return
        process = null
        runCatching {
            running.destroy()
            if (!running.waitFor(3, TimeUnit.SECONDS)) {
                running.destroyForcibly()
                running.waitFor(2, TimeUnit.SECONDS)
            }
        }
    }

    private fun binary(): File? {
        val dir = File(workDir, "bin").apply { mkdirs() }
        return when (normalized.engineId) {
            CatDnsProfile.ENGINE_STORM -> BundledBinary.extract(dir, "stormdns", "stormdns.exe")
            CatDnsProfile.ENGINE_COTTEN -> BundledBinary.extract(dir, "cottendns", "cottendns.exe")
            CatDnsProfile.ENGINE_SOAR -> BundledBinary.extract(dir, "soar-client", "soar-client.exe")
            else -> BundledBinary.extract(dir, "masterdns", "masterdns.exe")
        }
    }

    private fun fail(reason: String): Int {
        lastError = reason
        LogBus.append("E/CatDns $engine $reason")
        return -1
    }

    private fun awaitReady(proc: Process, port: Int, timeoutMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (!proc.isAlive || process !== proc || fatal) return false
            if (socksAnswers(port)) return true
            try {
                Thread.sleep(300)
            } catch (e: InterruptedException) {
                return false
            }
        }
        return false
    }

    private fun socksAnswers(port: Int): Boolean = runCatching {
        Socket().use { socket ->
            socket.connect(InetSocketAddress("127.0.0.1", port), 400)
            socket.soTimeout = 600
            socket.getOutputStream().write(byteArrayOf(0x05, 0x01, 0x00))
            socket.getOutputStream().flush()
            val reply = ByteArray(2)
            val read = socket.getInputStream().read(reply)
            read == 2 && reply[0] == 0x05.toByte()
        }
    }.getOrDefault(false)

    private fun inUse(port: Int): Boolean = try {
        ServerSocket().use { it.reuseAddress = true; it.bind(InetSocketAddress("127.0.0.1", port)); false }
    } catch (e: Exception) {
        true
    }

    companion object {
        private const val SOAR_CACHE_FILE = "soar-cache.txt"
        private const val READY_TIMEOUT_MS = 150_000L
        private val ERROR_WORDS = listOf("error", "failed", "fatal", "refused", "no usable", "panic")
        private val FATAL_WORDS = listOf("No valid connections", "MTU tests failed", "fatal", "panic")
    }
}

package com.v2ray.ang.core

import android.content.Context
import android.util.Log
import com.v2ray.ang.AppConfig
import com.v2ray.ang.enums.DnsEngine
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

/**
 * Owns the DNS engine process of the daemon (MasterDNS, StormDNS, CottenDNS or Soar): one live
 * session at a time on the loopback SOCKS5 port [socksPort], an exit callback the service reacts
 * to, output relayed into the app log, SOCKS readiness probing and cleanup of leftover processes.
 * It mirrors [AetherCoreManager] so a DNS profile runs in the same session flow as every other
 * profile.
 */
object DnsCoreManager {

    internal const val OWNER_ENV = "PATTNG_DNS_OWNER"
    internal const val SESSION_ENV = "PATTNG_DNS_SESSION"
    internal const val KEY_ENV = "PATTNG_DNS_KEY"

    private const val PROBE_TIMEOUT_MS = 1000
    private const val READY_POLL_MS = 500L
    private const val PROBE_EXIT_WAIT_MS = 3_000L
    private const val EXIT_WAIT_MS = 2_000L
    private const val EXIT_POLL_MS = 50L
    private const val WORK_DIR = "dns"
    private const val SOAR_CACHE_FILE = "soar-cache.txt"

    /** How long a session start waits for the loopback port check, as [AetherCoreManager.PORT_CHECK_WAIT_MS]. */
    internal const val PORT_CHECK_WAIT_MS = 10_000L

    private val procDir = File("/proc")
    private val socksAnswers = SocksAnswers(PROBE_TIMEOUT_MS)
    private val lifecycle = Executors.newSingleThreadExecutor { task ->
        Thread(task, "dns-core").apply { isDaemon = true }
    }

    /** The loopback port every DNS engine listens on and every DNS outbound dials. */
    val socksPort: Int get() = AppConfig.PORT_DNS_SOCKS.toInt()

    private class Session(
        val core: DnsCore,
        val arguments: List<String>,
        val context: Context,
        val onExit: () -> Unit,
    ) {
        var process: Process? = null
    }

    private val session = AtomicReference<Session?>(null)

    /** True while a session engine process is held. */
    val isRunning: Boolean get() = session.get() != null

    /** The key of the live session core, or null when none runs in this process. */
    val runningKey: String? get() = session.get()?.core?.key

    fun binary(context: Context, engine: DnsEngine): File =
        File(context.applicationInfo.nativeLibraryDir, engine.binaryName)

    fun isSupported(context: Context, engine: DnsEngine): Boolean =
        binary(context, engine).let { it.isFile && it.canExecute() }

    /** The directory the engine's configuration and resolver files are written into. */
    fun workDir(context: Context, engine: DnsEngine): File = File(File(context.filesDir, WORK_DIR), engine.logTag)

    /** The resolver cache file the Soar wrapper persists discovered resolvers in. */
    fun soarCacheFile(context: Context): String = File(File(context.filesDir, WORK_DIR), SOAR_CACHE_FILE).absolutePath

    internal fun answersSocks(port: Int = socksPort): Boolean = socksAnswers.answers(port)

    /**
     * Starts the session core [core]. With [afterProbes], the start first waits for the test cores
     * of this app to end, as the test service was told to cancel them.
     */
    @Synchronized
    fun start(context: Context, core: DnsCore, afterProbes: Boolean = false, onExit: () -> Unit) {
        stop()
        val appContext = context.applicationContext
        val cacheFile = if (core.engine == DnsEngine.SOAR) soarCacheFile(appContext) else null
        val work = workDir(appContext, core.engine)
        val next = Session(core, core.arguments(work), appContext, onExit)
        session.set(next)
        lifecycle.execute { open(next, cacheFile, afterProbes) }
    }

    private fun open(target: Session, cacheFile: String?, afterProbes: Boolean) {
        if (session.get() !== target) return
        if (afterProbes) {
            awaitProbeCores(target.context)
            if (session.get() !== target) return
        }
        reapStale(target.context)
        val work = workDir(target.context, target.core.engine)
        try {
            target.core.writeFiles(work, cacheFile)
            val process = startProcess(target.context, target.core, target.arguments, markSession = true)
            target.process = process
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "DnsCore: failed to launch ${target.core.engine.logTag}", e)
            if (session.compareAndSet(target, null)) target.onExit()
            return
        }
        thread(name = "dns-core-output-${target.core.engine.logTag}", isDaemon = true) { watch(target, target.process!!) }
    }

    /** Starts an engine process; stdin is closed right away so upstream failure prompts never wait. */
    internal fun startProcess(
        context: Context,
        core: DnsCore,
        arguments: List<String>,
        markSession: Boolean = false,
    ): Process {
        val work = workDir(context, core.engine).apply { mkdirs() }
        val command = listOf(binary(context, core.engine).absolutePath) + arguments
        val builder = ProcessBuilder(command).directory(work).redirectErrorStream(true)
        builder.environment().apply {
            put(OWNER_ENV, android.os.Process.myPid().toString())
            if (markSession) {
                put(SESSION_ENV, "1")
                put(KEY_ENV, core.key)
            }
            put("HOME", work.absolutePath)
            put("TMPDIR", context.cacheDir.absolutePath)
        }
        val process = builder.start()
        try {
            process.outputStream.close()
        } catch (_: IOException) {
        }
        return process
    }

    private fun watch(target: Session, process: Process) {
        try {
            process.inputStream.bufferedReader().forEachLine { line -> relay(line, target.core.engine.logTag) }
        } catch (e: IOException) {
            LogUtil.d(AppConfig.TAG, "DnsCore: output closed: ${e.message}")
        }
        val exitCode = process.waitFor()
        if (session.compareAndSet(target, null)) {
            LogUtil.e(AppConfig.TAG, "DnsCore: ${target.core.engine.logTag} exited on its own with code $exitCode")
            target.onExit()
        }
    }

    internal fun relay(line: String, source: String) {
        val text = line.trim()
        if (text.isEmpty()) return
        val message = "[dns:$source] $text"
        val lower = text.lowercase()
        when {
            "error" in lower || "failed" in lower || text.startsWith("panic") || text.startsWith("fatal") ->
                LogUtil.e(AppConfig.TAG, message)

            "warn" in lower -> LogUtil.w(AppConfig.TAG, message)
            else -> LogUtil.i(AppConfig.TAG, message)
        }
    }

    /** Stops the session core; the work runs on the core's executor, so a following start queues behind it. */
    @Synchronized
    fun stop() {
        val current = session.getAndSet(null) ?: return
        lifecycle.execute { current.process?.let { endProcess(it) } }
    }

    internal fun endProcess(process: Process, waitMs: Long = EXIT_WAIT_MS): Boolean {
        process.destroy()
        if (awaitProcess(process, waitMs)) return true
        process.destroyForcibly()
        awaitProcess(process, waitMs)
        return false
    }

    private fun awaitProcess(process: Process, waitMs: Long): Boolean = try {
        process.waitFor(waitMs, TimeUnit.MILLISECONDS) == true
    } catch (_: InterruptedException) {
        Thread.currentThread().interrupt()
        false
    }

    /** Whether the SOCKS5 listener of the session core answers; waits up to [timeoutMs]. */
    suspend fun awaitListening(timeoutMs: Long): Boolean =
        withTimeoutOrNull(timeoutMs) {
            while (isRunning) {
                if (withContext(Dispatchers.IO) { answersSocks() }) return@withTimeoutOrNull true
                delay(READY_POLL_MS)
            }
            false
        } ?: false

    /** Waits, on the lifecycle executor, for the test cores of this app to end; bounded. */
    private fun awaitProbeCores(context: Context) {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(PROBE_EXIT_WAIT_MS)
        while (System.nanoTime() < deadline) {
            val probes = coreProcesses(context).filter { it.ownerAlive != false && it.sessionMarked != true }
            if (probes.isEmpty()) return
            Thread.sleep(100)
        }
    }

    /**
     * Runs a core of its own, one that serves no session (a latency test): the process is ended
     * and its files stay in the engine's work directory once [block] returns. Null when it cannot
     * be started.
     */
    internal suspend fun <T> withProcess(
        context: Context,
        core: DnsCore,
        source: String = "dns-test",
        onOutput: (String) -> Unit = {},
        block: suspend (output: ReceiveChannel<String>) -> T?,
    ): T? = coroutineScope {
        val appContext = context.applicationContext
        val work = workDir(appContext, core.engine)
        val cacheFile = if (core.engine == DnsEngine.SOAR) soarCacheFile(appContext) else null
        val spawned = AtomicReference<Process?>(null)
        val process = try {
            withContext(Dispatchers.IO) {
                try {
                    core.writeFiles(work, cacheFile)
                    startProcess(appContext, core, core.arguments(work)).also(spawned::set)
                } catch (e: IOException) {
                    LogUtil.e(AppConfig.TAG, "DnsCore: failed to launch $source for ${core.engine.logTag}", e)
                    null
                }
            }
        } catch (e: CancellationException) {
            spawned.get()?.let { p -> withContext(NonCancellable + Dispatchers.IO) { endProcess(p) } }
            throw e
        } ?: return@coroutineScope null

        val output = Channel<String>(Channel.UNLIMITED)
        launch(Dispatchers.IO) { forward(process, source, onOutput, output) }
        try {
            ensureActive()
            block(output)
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { endProcess(process) }
        }
    }

    private fun forward(process: Process, source: String, onOutput: (String) -> Unit, output: Channel<String>) {
        try {
            process.inputStream.bufferedReader().forEachLine { line ->
                relay(line, source.removePrefix("dns-"))
                onOutput(line)
                output.trySend(line)
            }
        } catch (e: IOException) {
            LogUtil.d(AppConfig.TAG, "DnsCore: $source output closed: ${e.message}")
        } finally {
            output.close()
        }
    }

    // region process inspection and port checks (mirrors AetherCoreManager)

    internal class CoreProcess(
        val pid: Int,
        val argv: List<String>,
        val ownerAlive: Boolean?,
        val sessionMarked: Boolean?,
        val key: String?,
    )

    internal fun coreProcesses(context: Context): List<CoreProcess> {
        val binaries = DnsEngine.entries.map { binary(context, it).absolutePath }.toSet()
        val entries = procDir.listFiles() ?: return emptyList()
        return entries.mapNotNull { entry ->
            val pid = entry.name.toIntOrNull() ?: return@mapNotNull null
            val argv = readNulSeparated(File(entry, "cmdline")) ?: return@mapNotNull null
            if (argv.firstOrNull() !in binaries) return@mapNotNull null
            val environ = readNulSeparated(File(entry, "environ"))
            val ownerAlive = ownerPid(environ)?.let { File(procDir, it.toString()).isDirectory }
            CoreProcess(pid, argv, ownerAlive, environ?.let(::isSessionMarked), environ?.let(::keyOf))
        }
    }

    internal fun isStale(process: CoreProcess): Boolean = process.ownerAlive == false

    internal fun ownerPid(environ: List<String>?): Int? =
        environ?.firstOrNull { it.startsWith("$OWNER_ENV=") }?.substringAfter('=')?.toIntOrNull()

    internal fun isSessionMarked(environ: List<String>): Boolean = environ.any { it.startsWith("$SESSION_ENV=") }

    internal fun keyOf(environ: List<String>): String? =
        environ.firstOrNull { it.startsWith("$KEY_ENV=") }?.substringAfter('=')?.takeIf { it.isNotEmpty() }

    /** The daemon's live session engine as /proc shows it, or null without one. */
    internal fun sessionProcess(context: Context): CoreProcess? =
        coreProcesses(context).firstOrNull { it.ownerAlive != false && it.sessionMarked == true }

    internal fun canListProcesses(): Boolean = procDir.listFiles() != null

    private fun readNulSeparated(file: File): List<String>? = try {
        AetherCoreManager.nulSeparated(file.readBytes().toString(Charsets.UTF_8))
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }

    /** Kills leftover engine processes of this app whose owning app process is gone. */
    internal fun reapStale(context: Context): Set<Int> {
        val killed = mutableSetOf<Int>()
        for (process in coreProcesses(context)) {
            if (!isStale(process)) continue
            LogUtil.w(AppConfig.TAG, "DnsCore: killing leftover DNS engine process, pid=${process.pid}")
            android.os.Process.killProcess(process.pid)
            killed += process.pid
        }
        return killed
    }

    internal sealed interface PortCheck {
        data object Free : PortCheck
        data class Taken(val port: Int) : PortCheck
        data class Unchecked(val cause: Exception? = null) : PortCheck
    }

    internal fun isPortFree(port: Int): Boolean = try {
        ServerSocket().use { socket ->
            socket.reuseAddress = true
            socket.bind(InetSocketAddress(AppConfig.LOOPBACK, port))
        }
        true
    } catch (_: IOException) {
        false
    }

    /**
     * Checks, before Xray starts a session on [core], that the loopback port the engine binds is
     * free: Xray outbounds dial it as soon as it runs, so a program already listening there would
     * take that traffic. Runs on the core's executor, behind the stop of the previous engine.
     */
    internal fun checkSessionPort(context: Context, port: Int, timeoutMs: Long = PORT_CHECK_WAIT_MS): PortCheck {
        val appContext = context.applicationContext
        return AetherCoreManager.awaitOn(lifecycle, timeoutMs) {
            try {
                val killed = reapStale(appContext)
                awaitGone(killed)
                if (isPortFree(port)) PortCheck.Free else PortCheck.Taken(port)
            } catch (e: Exception) {
                PortCheck.Unchecked(e)
            }
        } ?: PortCheck.Unchecked()
    }

    private fun awaitGone(pids: Set<Int>, waitMs: Long = EXIT_WAIT_MS): Boolean {
        if (pids.isEmpty()) return true
        val deadline = System.currentTimeMillis() + waitMs
        while (System.currentTimeMillis() < deadline) {
            if (pids.none { File(procDir, it.toString()).isDirectory }) return true
            Thread.sleep(EXIT_POLL_MS)
        }
        return pids.none { File(procDir, it.toString()).isDirectory }
    }

    /** Maps an engine output line to a log priority, as [AetherCoreManager.outputPriority]. */
    internal fun outputPriority(line: String): Int {
        val lower = line.lowercase()
        return when {
            "error" in lower || "failed" in lower || lower.startsWith("panic") || lower.startsWith("fatal") -> Log.ERROR
            "warn" in lower -> Log.WARN
            else -> Log.INFO
        }
    }
}

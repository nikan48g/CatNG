package com.v2ray.ang.core

import android.app.Service
import android.content.Context
import android.net.VpnService
import com.uacspoofer.mobile.engine.direct.DirectNative
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.uac.UacPowNative
import com.v2ray.ang.enums.UacEngine
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

/** Owns the single native UAC engine session (Tor, PoW or Direct) and its loopback SOCKS5 port. */
object UacCoreManager {
    val socksPort: Int get() = AppConfig.PORT_UAC_SOCKS.toInt()
    private const val READY_TIMEOUT_MS = 150_000L
    private const val READY_POLL_MS = 400L
    private const val NATIVE_STACK_BYTES = 8L * 1024 * 1024
    private val answers = SocksAnswers(500)
    private val lifecycle = Executors.newSingleThreadExecutor { task ->
        Thread(null, task, "uac-core", NATIVE_STACK_BYTES).apply { isDaemon = true }
    }

    private class Session(
        val core: UacCore,
        val context: Context,
        val service: Service?,
        val onExit: () -> Unit,
    ) {
        var process: Process? = null
    }

    private val session = AtomicReference<Session?>(null)

    val isRunning: Boolean get() = session.get() != null
    val runningKey: String? get() = session.get()?.core?.key

    fun isSupported(context: Context, engine: UacEngine): Boolean {
        val dir = File(context.applicationInfo.nativeLibraryDir)
        return when (engine) {
            UacEngine.XRAY -> true
            UacEngine.TOR -> File(dir, "libtor.so").let { it.isFile } && File(dir, "libwebtunnel.so").isFile
            UacEngine.POW -> File(dir, "libuacaether.so").isFile && File(dir, "libuacaether_jni.so").isFile
            UacEngine.DIRECT -> File(dir, "libDirect.so").isFile && File(dir, "libdirect_jni.so").isFile
        }
    }

    @Synchronized
    fun start(context: Context, service: Service?, core: UacCore, onExit: () -> Unit) {
        stop()
        val appContext = context.applicationContext
        val next = Session(core, appContext, service, onExit)
        session.set(next)
        lifecycle.execute { open(next) }
    }

    private fun open(target: Session) {
        if (session.get() !== target) return
        val context = target.context
        val core = target.core
        val engine = core.engine
        try {
            when (engine) {
                UacEngine.TOR -> startTor(target)
                UacEngine.POW -> {
                    val lib = File(context.applicationInfo.nativeLibraryDir, "libuacaether.so")
                    check(UacPowNative.init(lib)) { UacPowNative.unavailableReason() }
                    UacPowNative.attachIfNeeded(target.service)
                    val config = UacRuntimeConfig.powConfig(context, core.options, core.port)
                    val prepared = UacPowNative.prepare(config)
                    check(prepared == 0) { "UAC PoW prepare failed: ${UacPowNative.lastError().ifBlank { "code $prepared" }}" }
                    val started = UacPowNative.start(config)
                    check(started == 0) { "UAC PoW start failed: ${UacPowNative.lastError().ifBlank { "code $started" }}" }
                }
                UacEngine.DIRECT -> {
                    check(DirectNative.available) { DirectNative.unavailableReason() }
                    (target.service as? VpnService)?.let { DirectNative.attach(it) }
                    val config = UacRuntimeConfig.directConfig(context, core.options, core.port)
                    val started = DirectNative.startProxy(config)
                    check(started == 0) { "UAC Direct start failed: ${DirectNative.lastError().ifBlank { "code $started" }}" }
                }
                UacEngine.XRAY -> error("UAC Xray uses the app Xray core")
            }
        } catch (error: Throwable) {
            fail(target, "UAC ${engine.title} failed to start: ${error.message ?: error.javaClass.simpleName}")
            return
        }

        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(READY_TIMEOUT_MS)
        while (session.get() === target) {
            if (answers.answers(core.port)) {
                LogUtil.i(AppConfig.TAG, "[uac:${engine.logTag}] SOCKS ready on 127.0.0.1:${core.port}")
                return
            }
            if (engine == UacEngine.TOR) {
                val process = target.process
                if (process != null && !process.isAlive) {
                    fail(target, "UAC Tor exited before opening its SOCKS port (code ${process.exitValue()})")
                    return
                }
            }
            if (System.nanoTime() >= deadline) {
                fail(target, "UAC ${engine.title} did not open its SOCKS port within ${READY_TIMEOUT_MS / 1000}s")
                return
            }
            try {
                Thread.sleep(READY_POLL_MS)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                break
            }
        }
    }

    private fun startTor(target: Session) {
        val context = target.context
        val workDir = UacRuntimeConfig.torWorkDir(context)
        val dataDir = File(workDir, "data").apply { mkdirs() }
        val cacheDir = File(workDir, "cache").apply { mkdirs() }
        val rc = File(workDir, "torrc").apply {
            writeText(UacRuntimeConfig.torrc(context, target.core.options, target.core.port), Charsets.UTF_8)
        }
        val tor = File(context.applicationInfo.nativeLibraryDir, "libtor.so")
        check(tor.isFile) { "libtor.so is missing" }
        val builder = ProcessBuilder(
            tor.absolutePath,
            "-f", rc.absolutePath,
            "--RunAsDaemon", "0",
            "--ignore-missing-torrc",
            "--DataDirectory", dataDir.absolutePath,
            "--CacheDirectory", cacheDir.absolutePath,
            "--TruncateLogFile", "1",
        ).directory(workDir).redirectErrorStream(true)
        builder.environment().apply {
            put("LD_LIBRARY_PATH", context.applicationInfo.nativeLibraryDir)
            put("HOME", context.filesDir.absolutePath)
            put("TMPDIR", context.cacheDir.absolutePath)
        }
        val process = builder.start()
        runCatching { process.outputStream.close() }
        target.process = process
        thread(name = "uac-tor-output", isDaemon = true) {
            try {
                process.inputStream.bufferedReader().forEachLine { line ->
                    val text = line.trim()
                    if (text.isNotEmpty()) LogUtil.i(AppConfig.TAG, "[uac:tor] $text")
                }
            } catch (_: IOException) {
            }
            val code = runCatching { process.waitFor() }.getOrDefault(-1)
            if (session.compareAndSet(target, null)) {
                LogUtil.e(AppConfig.TAG, "[uac:tor] process exited with code $code")
                cleanup(target)
                target.onExit()
            }
        }
    }

    private fun fail(target: Session, message: String) {
        LogUtil.e(AppConfig.TAG, message)
        if (session.compareAndSet(target, null)) {
            cleanup(target)
            target.onExit()
        }
    }

    @Synchronized
    fun stop() {
        val current = session.getAndSet(null) ?: return
        when (current.core.engine) {
            UacEngine.POW -> runCatching { UacPowNative.cancelPrepare() }
            UacEngine.DIRECT -> runCatching { DirectNative.stop() }
            else -> Unit
        }
        lifecycle.execute { cleanup(current) }
    }

    private fun cleanup(target: Session) {
        val core = target.core
        if (core.engine == UacEngine.TOR) {
            val process = target.process
            target.process = null
            process?.let { p ->
                runCatching { p.destroy() }
                if (runCatching { p.waitFor(1500, TimeUnit.MILLISECONDS) }.getOrDefault(false) != true) {
                    runCatching { p.destroyForcibly() }
                }
            }
        } else if (core.engine == UacEngine.POW) {
            runCatching { UacPowNative.setIdle(false) }
            runCatching { UacPowNative.stop() }
            runCatching { UacPowNative.detach() }
        } else if (core.engine == UacEngine.DIRECT) {
            runCatching { DirectNative.setIdle(false) }
            runCatching { DirectNative.stop() }
            runCatching { DirectNative.detach() }
        }
    }

    suspend fun awaitListening(timeoutMs: Long): Boolean = withTimeoutOrNull(timeoutMs) {
        while (isRunning) {
            if (answers.answers(socksPort)) return@withTimeoutOrNull true
            delay(250L)
        }
        false
    } ?: false

    fun stoppedMessage(context: Context): String = context.getString(R.string.uac_core_stopped)
}

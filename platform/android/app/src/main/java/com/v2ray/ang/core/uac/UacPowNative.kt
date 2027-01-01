package com.v2ray.ang.core.uac

import android.app.Service
import android.net.VpnService
import java.io.File

/** JNI bridge to the UAC Aether/WARP PoW core (libuacaether.so). */
object UacPowNative {
    private val loadError = runCatching { System.loadLibrary("uacaether_jni") }.exceptionOrNull()
    private val initLock = Any()
    @Volatile private var initialized = false
    @Volatile private var initFailure = ""

    val available: Boolean get() = loadError == null && initialized

    fun init(library: File): Boolean {
        if (initialized) return true
        if (loadError != null) return false
        synchronized(initLock) {
            if (initialized) return true
            if (initFailure.isNotEmpty()) return false
            if (!library.isFile) {
                initFailure = "UAC PoW core is missing: ${library.name}"
                return false
            }
            val ok = runCatching { nativeInit(library.absolutePath) }.getOrDefault(false)
            if (ok) {
                initialized = true
            } else {
                initFailure = runCatching { nativeLoadError() }.getOrDefault("")
                    .ifBlank { "UAC PoW core could not be loaded" }
            }
            return initialized
        }
    }

    fun unavailableReason(): String =
        loadError?.message ?: initFailure.ifBlank { "UAC PoW native core is unavailable" }

    fun prepare(config: String): Int = if (available) nativePrepare(config) else -1
    fun cancelPrepare(): Int = if (available) nativeCancelPrepare() else 0
    fun lastResult(): String = if (available) nativeLastResult() else ""
    fun start(config: String): Int = if (available) nativeStart(config) else -1
    fun stop(): Int = if (available) runCatching { nativeStop() }.getOrDefault(0) else 0
    fun isRunning(): Boolean = available && runCatching { nativeIsRunning() }.getOrDefault(false)
    fun isReady(): Boolean = available && runCatching { nativeIsReady() }.getOrDefault(false)
    fun lastError(): String = if (available) runCatching { nativeLastError() }.getOrDefault("") else unavailableReason()
    fun lastLog(): String = if (available) runCatching { nativeLastLog() }.getOrDefault("") else ""
    fun setIdle(idle: Boolean) {
        if (available) runCatching { nativeSetIdle(idle) }
    }

    fun attach(service: Service) {
        if (!available) return
        when (service) {
            is VpnService -> runCatching { nativeAttach(service) }
        }
    }

    fun attachIfNeeded(service: Service?) {
        if (service is VpnService) attach(service)
    }

    fun detach() {
        if (available) runCatching { nativeDetach() }
    }

    @JvmStatic private external fun nativeInit(path: String): Boolean
    @JvmStatic private external fun nativeLoadError(): String
    @JvmStatic private external fun nativePrepare(config: String): Int
    @JvmStatic private external fun nativeCancelPrepare(): Int
    @JvmStatic private external fun nativeLastResult(): String
    @JvmStatic private external fun nativeStart(config: String): Int
    @JvmStatic private external fun nativeStop(): Int
    @JvmStatic private external fun nativeIsRunning(): Boolean
    @JvmStatic private external fun nativeIsReady(): Boolean
    @JvmStatic private external fun nativeLastError(): String
    @JvmStatic private external fun nativeLastLog(): String
    @JvmStatic private external fun nativeSetIdle(idle: Boolean)
    @JvmStatic private external fun nativeAttach(service: Service)
    @JvmStatic private external fun nativeDetach()
}

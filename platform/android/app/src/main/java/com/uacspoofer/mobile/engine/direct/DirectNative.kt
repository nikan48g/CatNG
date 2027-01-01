package com.uacspoofer.mobile.engine.direct

import android.net.VpnService

/** Minimal JNI bridge to the UAC Direct core (libDirect.so), matching UAC's native symbols. */
internal object DirectNative {
    private val loadError = runCatching {
        System.loadLibrary("Direct")
        System.loadLibrary("direct_jni")
    }.exceptionOrNull()

    val available: Boolean get() = loadError == null
    fun unavailableReason(): String = loadError?.message ?: "UAC Direct native library failed to load"

    @Synchronized
    fun attach(service: VpnService) {
        check(available) { unavailableReason() }
        nativeAttach(service)
        nativeSetIdle(false)
    }

    @Synchronized
    fun setIdle(value: Boolean) {
        if (available) nativeSetIdle(value)
    }

    fun detach() {
        if (available) runCatching { nativeDetach() }
    }

    fun startProxy(config: String): Int = if (available) nativeStart(config) else -1
    fun stop(): Int = if (available) runCatching { nativeStop() }.getOrDefault(0) else 0
    fun isRunning(): Boolean = available && runCatching { nativeIsRunning() }.getOrDefault(false)
    fun isReady(): Boolean = available && runCatching { nativeIsReady() }.getOrDefault(false)
    fun lastError(): String = if (available) runCatching { nativeLastError() }.getOrDefault("") else unavailableReason()
    fun lastLog(): String = if (available) runCatching { nativeLastLog() }.getOrDefault("") else ""
    fun takeScan(): String = if (available) runCatching { nativeTakeScan() }.getOrDefault("") else ""

    @JvmStatic private external fun nativeAttach(service: VpnService)
    @JvmStatic private external fun nativeDetach()
    @JvmStatic private external fun nativeStart(config: String): Int
    @JvmStatic private external fun nativeStop(): Int
    @JvmStatic private external fun nativeIsRunning(): Boolean
    @JvmStatic private external fun nativeIsReady(): Boolean
    @JvmStatic private external fun nativeLastError(): String
    @JvmStatic private external fun nativeLastLog(): String
    @JvmStatic private external fun nativeTakeScan(): String
    @JvmStatic private external fun nativeSetIdle(idle: Boolean)
}

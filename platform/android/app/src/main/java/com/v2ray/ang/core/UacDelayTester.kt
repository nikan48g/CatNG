package com.v2ray.ang.core

import android.content.Context
import com.v2ray.ang.dto.entities.ProfileItem
import java.util.concurrent.TimeUnit

/** Measures the live UAC native engine session; untested when no session is running that core. */
object UacDelayTester {
    private const val WAIT_READY_MS = 1_000L
    private const val PROBE_BUDGET_MS = 20_000L

    suspend fun measure(context: Context, profile: ProfileItem, url: String): Long {
        val core = UacCore.of(profile)
        if (!UacCoreManager.isRunning || UacCoreManager.runningKey != core.key) {
            return AetherDelayTester.UNTESTED
        }
        if (!UacCoreManager.awaitListening(WAIT_READY_MS)) return AetherDelayTester.UNTESTED
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(PROBE_BUDGET_MS)
        return AetherDelayTester.cancellableRequestDelay(UacCoreManager.socksPort, url, deadline)
    }
}

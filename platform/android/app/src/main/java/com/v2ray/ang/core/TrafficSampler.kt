package com.v2ray.ang.core

import android.os.SystemClock
import com.v2ray.ang.dto.OutboundTrafficStat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * One shared traffic poller for the whole app.
 *
 * [CoreServiceManager.queryAllOutboundTrafficStats] resets the core's outbound counters, so the
 * Home monitor and the speed notification must read the same samples instead of querying on
 * their own (which would steal each other's traffic). Polling only runs while at least one
 * consumer holds a reference, and the query runs on [Dispatchers.IO].
 */
object TrafficSampler {

    data class Sample(
        val stats: List<OutboundTrafficStat>,
        val timestampMs: Long,
    )

    private const val POLL_INTERVAL_MS = 1_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _samples = MutableSharedFlow<Sample>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val samples: SharedFlow<Sample> = _samples.asSharedFlow()

    private val lock = Any()
    private var subscribers = 0
    private var pollJob: Job? = null

    private val query: () -> List<OutboundTrafficStat> = {
        CoreServiceManager.queryAllOutboundTrafficStats()
    }
    private val clock: () -> Long = { SystemClock.elapsedRealtime() }

    fun retain() {
        synchronized(lock) {
            subscribers++
            if (subscribers == 1) startLocked()
        }
    }

    fun release() {
        synchronized(lock) {
            if (subscribers > 0) subscribers--
            if (subscribers == 0) {
                pollJob?.cancel()
                pollJob = null
            }
        }
    }

    private fun startLocked() {
        pollJob = scope.launch {
            while (isActive) {
                delay(POLL_INTERVAL_MS)
                val stats = runCatching { query() }.getOrDefault(emptyList())
                _samples.emit(Sample(stats, clock()))
            }
        }
    }
}

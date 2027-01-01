package com.v2ray.ang.core

import android.os.SystemClock
import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.OutboundTrafficStat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrafficSample(
    val uploadBytes: Long = 0,
    val downloadBytes: Long = 0,
)

data class ConnectionStats(
    val downloadBps: Long = 0,
    val uploadBps: Long = 0,
    val totalBytes: Long = 0,
    val sessionSeconds: Long = 0,
)

object TrafficMath {

    fun aggregate(stats: List<OutboundTrafficStat>): TrafficSample {
        var upload = 0L
        var download = 0L
        stats.forEach { stat ->
            if (stat.tag == AppConfig.TAG_EXIT_NODE || stat.tag == AppConfig.TAG_BLOCKED) {
                return@forEach
            }
            when (stat.direction) {
                AppConfig.UPLINK -> upload += stat.value
                AppConfig.DOWNLINK -> download += stat.value
            }
        }
        return TrafficSample(uploadBytes = upload, downloadBytes = download)
    }

    fun bytesPerSecond(bytes: Long, elapsedMs: Long): Long {
        if (elapsedMs <= 0L) return 0L
        return bytes * 1000L / elapsedMs
    }
}

/**
 * Collects the shared [TrafficSampler] samples while the Home screen is connected.
 *
 * The session (start time, total bytes, elapsed seconds) survives a lifecycle pause: when the
 * collecting scope is cancelled the samples stop, but only an explicit disconnect ([update]
 * with `isRunning`/`connected` false, or [reset]) clears the counters. Polling itself happens in
 * [TrafficSampler] on the IO dispatcher; this monitor only aggregates on the collector thread.
 */
class ConnectionStatsMonitor(
    private val samples: Flow<TrafficSampler.Sample> = TrafficSampler.samples,
    private val acquire: () -> Unit = { TrafficSampler.retain() },
    private val release: () -> Unit = { TrafficSampler.release() },
    private val elapsedMs: () -> Long = { SystemClock.elapsedRealtime() },
) {
    private val _stats = MutableStateFlow(ConnectionStats())
    val stats: StateFlow<ConnectionStats> = _stats.asStateFlow()

    private var job: Job? = null
    private var sessionActive = false
    private var sessionStartMs = 0L
    private var lastSampleMs = 0L

    fun update(scope: CoroutineScope, isRunning: Boolean, connected: Boolean) {
        if (!isRunning || !connected) {
            reset()
            return
        }
        if (job?.isActive == true) return

        if (!sessionActive) {
            sessionActive = true
            sessionStartMs = elapsedMs()
            lastSampleMs = sessionStartMs
            _stats.value = ConnectionStats()
        }
        job = scope.launch {
            acquire()
            try {
                samples.collect { sample -> handleSample(sample) }
            } finally {
                release()
            }
        }
    }

    private fun handleSample(sample: TrafficSampler.Sample) {
        val aggregate = TrafficMath.aggregate(sample.stats)
        val timestamp = if (sample.timestampMs > 0L) sample.timestampMs else elapsedMs()
        val elapsed = (timestamp - lastSampleMs).coerceAtLeast(1L)
        lastSampleMs = timestamp
        val sessionSeconds = ((timestamp - sessionStartMs) / 1_000L).coerceAtLeast(0L)
        _stats.update { old ->
            old.copy(
                downloadBps = TrafficMath.bytesPerSecond(aggregate.downloadBytes, elapsed),
                uploadBps = TrafficMath.bytesPerSecond(aggregate.uploadBytes, elapsed),
                totalBytes = old.totalBytes + aggregate.uploadBytes + aggregate.downloadBytes,
                sessionSeconds = sessionSeconds,
            )
        }
    }

    fun reset() {
        job?.cancel()
        job = null
        sessionActive = false
        sessionStartMs = 0L
        lastSampleMs = 0L
        _stats.value = ConnectionStats()
    }
}

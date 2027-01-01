package com.v2ray.ang.core

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.OutboundTrafficStat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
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

class ConnectionStatsMonitor(
    private val query: () -> List<OutboundTrafficStat> = { CoreServiceManager.queryAllOutboundTrafficStats() },
    private val elapsedMs: () -> Long = { android.os.SystemClock.elapsedRealtime() },
    private val pollIntervalMs: Long = 1_000L,
) {
    private val _stats = MutableStateFlow(ConnectionStats())
    val stats: StateFlow<ConnectionStats> = _stats.asStateFlow()

    private var job: Job? = null

    fun update(scope: CoroutineScope, isRunning: Boolean, connected: Boolean) {
        if (!isRunning || !connected) {
            reset()
            return
        }
        if (job?.isActive == true) return

        _stats.value = ConnectionStats()
        var lastPollMs = elapsedMs()
        job = scope.launch {
            while (isActive) {
                delay(pollIntervalMs)
                val now = elapsedMs()
                val sample = runCatching { TrafficMath.aggregate(query()) }
                    .getOrDefault(TrafficSample())
                val elapsed = (now - lastPollMs).coerceAtLeast(1L)
                lastPollMs = now
                val seconds = (pollIntervalMs / 1000L).coerceAtLeast(0L)
                _stats.update { old ->
                    old.copy(
                        downloadBps = TrafficMath.bytesPerSecond(sample.downloadBytes, elapsed),
                        uploadBps = TrafficMath.bytesPerSecond(sample.uploadBytes, elapsed),
                        totalBytes = old.totalBytes + sample.uploadBytes + sample.downloadBytes,
                        sessionSeconds = old.sessionSeconds + seconds,
                    )
                }
            }
        }
    }

    fun reset() {
        job?.cancel()
        job = null
        _stats.value = ConnectionStats()
    }
}

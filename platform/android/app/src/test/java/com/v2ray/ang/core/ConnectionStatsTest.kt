package com.v2ray.ang.core

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.OutboundTrafficStat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionStatsTest {

    @Test
    fun aggregateSumsProxyAndDirectAndIgnoresExitNodeAndBlocked() {
        val stats = listOf(
            OutboundTrafficStat("proxy", AppConfig.UPLINK, 100),
            OutboundTrafficStat("proxy", AppConfig.DOWNLINK, 200),
            OutboundTrafficStat(AppConfig.TAG_DIRECT, AppConfig.UPLINK, 30),
            OutboundTrafficStat(AppConfig.TAG_DIRECT, AppConfig.DOWNLINK, 40),
            OutboundTrafficStat(AppConfig.TAG_EXIT_NODE, AppConfig.UPLINK, 999),
            OutboundTrafficStat(AppConfig.TAG_EXIT_NODE, AppConfig.DOWNLINK, 888),
            OutboundTrafficStat(AppConfig.TAG_BLOCKED, AppConfig.DOWNLINK, 500),
        )
        assertEquals(TrafficSample(uploadBytes = 130, downloadBytes = 240), TrafficMath.aggregate(stats))
    }

    @Test
    fun bytesPerSecondUsesElapsedAndReturnsZeroForNonPositiveElapsed() {
        assertEquals(0L, TrafficMath.bytesPerSecond(1_000, 0))
        assertEquals(0L, TrafficMath.bytesPerSecond(1_000, -5))
        assertEquals(750L, TrafficMath.bytesPerSecond(1_500, 2_000))
        assertEquals(1_000L, TrafficMath.bytesPerSecond(1, 1))
    }

    @Test
    fun monitorAccumulatesWhileConnectedAndResetsWhenStopped() = runTest {
        val samples = MutableSharedFlow<TrafficSampler.Sample>(extraBufferCapacity = 8)
        var now = 0L
        var acquires = 0
        var releases = 0
        val monitor = ConnectionStatsMonitor(
            samples = samples,
            acquire = { acquires++ },
            release = { releases++ },
            elapsedMs = { now },
        )

        monitor.update(this, isRunning = true, connected = true)
        runCurrent()
        assertEquals(1, acquires)

        now = 1_000
        samples.emit(
            TrafficSampler.Sample(
                stats = listOf(
                    OutboundTrafficStat("proxy", AppConfig.UPLINK, 500),
                    OutboundTrafficStat("proxy", AppConfig.DOWNLINK, 1_000),
                ),
                timestampMs = 1_000,
            )
        )
        runCurrent()
        assertEquals(
            ConnectionStats(downloadBps = 1_000, uploadBps = 500, totalBytes = 1_500, sessionSeconds = 1),
            monitor.stats.value,
        )

        now = 2_000
        samples.emit(
            TrafficSampler.Sample(
                stats = listOf(
                    OutboundTrafficStat("proxy", AppConfig.UPLINK, 500),
                    OutboundTrafficStat("proxy", AppConfig.DOWNLINK, 1_000),
                ),
                timestampMs = 2_000,
            )
        )
        runCurrent()
        assertEquals(
            ConnectionStats(downloadBps = 1_000, uploadBps = 500, totalBytes = 3_000, sessionSeconds = 2),
            monitor.stats.value,
        )

        monitor.update(this, isRunning = false, connected = false)
        runCurrent()
        assertEquals(ConnectionStats(), monitor.stats.value)
        assertEquals(1, releases)

        samples.emit(TrafficSampler.Sample(emptyList(), timestampMs = 3_000))
        runCurrent()
        assertEquals(ConnectionStats(), monitor.stats.value)
        assertEquals(1, acquires)
    }

    @Test
    fun monitorKeepsSessionAcrossPausedCollectionAndResetsOnlyOnDisconnect() = runTest {
        val samples = MutableSharedFlow<TrafficSampler.Sample>(extraBufferCapacity = 8)
        var now = 0L
        var acquires = 0
        var releases = 0
        val monitor = ConnectionStatsMonitor(
            samples = samples,
            acquire = { acquires++ },
            release = { releases++ },
            elapsedMs = { now },
        )

        val firstScope = CoroutineScope(coroutineContext + Job(coroutineContext[Job]))
        monitor.update(firstScope, isRunning = true, connected = true)
        runCurrent()
        now = 1_000
        samples.emit(
            TrafficSampler.Sample(
                stats = listOf(OutboundTrafficStat("proxy", AppConfig.DOWNLINK, 1_000)),
                timestampMs = 1_000,
            )
        )
        runCurrent()
        assertEquals(
            ConnectionStats(downloadBps = 1_000, uploadBps = 0, totalBytes = 1_000, sessionSeconds = 1),
            monitor.stats.value,
        )

        // Lifecycle pause cancels the collecting scope while the connection stays up.
        firstScope.cancel()
        runCurrent()
        assertEquals(1, releases)
        assertEquals(
            ConnectionStats(downloadBps = 1_000, uploadBps = 0, totalBytes = 1_000, sessionSeconds = 1),
            monitor.stats.value,
        )

        now = 3_000
        monitor.update(this, isRunning = true, connected = true)
        runCurrent()
        assertEquals(2, acquires)
        samples.emit(
            TrafficSampler.Sample(
                stats = listOf(OutboundTrafficStat("proxy", AppConfig.DOWNLINK, 500)),
                timestampMs = 3_000,
            )
        )
        runCurrent()
        assertEquals(
            ConnectionStats(downloadBps = 250, uploadBps = 0, totalBytes = 1_500, sessionSeconds = 3),
            monitor.stats.value,
        )

        monitor.update(this, isRunning = false, connected = false)
        runCurrent()
        assertEquals(ConnectionStats(), monitor.stats.value)
        assertEquals(2, releases)
    }
}

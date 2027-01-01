package com.v2ray.ang.core

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.OutboundTrafficStat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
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
        var now = 0L
        var calls = 0
        val monitor = ConnectionStatsMonitor(
            query = {
                calls++
                listOf(
                    OutboundTrafficStat("proxy", AppConfig.UPLINK, 500),
                    OutboundTrafficStat("proxy", AppConfig.DOWNLINK, 1_000),
                )
            },
            elapsedMs = { now },
            pollIntervalMs = 1_000L,
        )

        monitor.update(this, isRunning = true, connected = true)
        now = 1_000
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(
            ConnectionStats(downloadBps = 1_000, uploadBps = 500, totalBytes = 1_500, sessionSeconds = 1),
            monitor.stats.value,
        )

        now = 2_000
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(
            ConnectionStats(downloadBps = 1_000, uploadBps = 500, totalBytes = 3_000, sessionSeconds = 2),
            monitor.stats.value,
        )
        val callsBeforeStop = calls

        monitor.update(this, isRunning = false, connected = false)
        assertEquals(ConnectionStats(), monitor.stats.value)
        now = 4_000
        advanceTimeBy(2_000)
        runCurrent()
        assertEquals(callsBeforeStop, calls)
        assertEquals(ConnectionStats(), monitor.stats.value)
    }
}

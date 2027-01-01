package com.v2ray.ang.service

import android.content.Context
import com.v2ray.ang.core.AetherDelayTester
import com.v2ray.ang.core.CoreConfigContextBuilder
import com.v2ray.ang.core.CoreConfigManager
import com.v2ray.ang.core.CoreNativeManager
import com.v2ray.ang.core.DnsDelayTester
import com.v2ray.ang.core.UacDelayTester
import com.v2ray.ang.dto.RealPingEvent
import com.v2ray.ang.dto.entities.ProfileEntry
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.extension.isComplexType
import com.v2ray.ang.extension.isDnsEngine
import com.v2ray.ang.extension.isNotNullEmpty
import com.v2ray.ang.extension.isUacEngine
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.handler.SpeedtestManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

internal object RealPingExecutionLimiter {
    private val customConfigMutex = Mutex()

    suspend fun <T> run(configType: EConfigType, block: () -> T): T {
        // Custom profiles bypass speed-test trimming and start complete Xray configs.
        // Parallel teardown can abort the native probe process, so serialize their
        // JNI measurements globally across batches.
        return if (configType == EConfigType.CUSTOM) {
            customConfigMutex.withLock { block() }
        } else {
            block()
        }
    }
}

/**
 * Worker that runs a batch of real-ping tests independently.
 * Each batch owns its own CoroutineScope/dispatcher and can be cancelled separately.
 */
class RealPingWorkerService(
    private val context: Context,
    private val guids: List<String>,
    private val onlyTcp: Boolean = false,
    private val onEvent: (RealPingEvent) -> Unit = {}
) {
    private val job = SupervisorJob()
    private val concurrency = SettingsManager.getRealPingConcurrency()
    private val dispatcher = Executors.newFixedThreadPool(if (onlyTcp) concurrency * 2 else concurrency).asCoroutineDispatcher()
    private val scope = CoroutineScope(job + dispatcher + CoroutineName("RealPingBatchWorker"))

    // Names the measurements of this batch in the native core, so that cancel() ends them and no other batch's
    private val batch = UUID.randomUUID().toString()

    private val runningCount = AtomicInteger(0)
    private val totalCount = AtomicInteger(0)

    fun start() {
        val jobs = guids.map { guid ->
            totalCount.incrementAndGet()
            scope.launch {
                runningCount.incrementAndGet()
                try {
                    val result = if (onlyTcp) startTcping(guid) else startRealPing(guid)
                    if (scope.isActive) {
                        onEvent(RealPingEvent.Result(guid, result))
                    }
                } catch (_: Throwable) {
                    // ignore
                } finally {
                    val count = totalCount.decrementAndGet()
                    val left = runningCount.decrementAndGet()
                    if (scope.isActive) {
                        onEvent(RealPingEvent.Progress("$left / $count"))
                    }
                }
            }
        }

        scope.launch {
            try {
                joinAll(*jobs.toTypedArray())
                if (isActive) {
                    onEvent(RealPingEvent.Finish("0"))
                }
            } catch (_: CancellationException) {
                // If cancelled, don't send finish event to avoid confusion
            } finally {
                close()
            }
        }
    }

    fun cancel() {
        job.cancel()
        // A measurement blocks its thread in the native core, where a cancelled coroutine does not reach it. The
        // native call runs on a thread of its own: cancel() is often called on the main thread of a service.
        thread(name = "RealPingCancel") { CoreNativeManager.cancelOutboundDelays(batch) }
    }

    private fun close() {
        try {
            dispatcher.close()
        } catch (_: Throwable) {
            // ignore
        }
    }

    private suspend fun startRealPing(guid: String): Long {
        val retFailure = -1L

        val config = MmkvManager.decodeServerConfig(guid) ?: return retFailure
        // An Aether profile is measured through its core alone, unless its subscription chains it with
        // other hops: then it is measured as the chain it runs in, as every chained profile is.
        if (config.configType == EConfigType.AETHER && !CoreConfigContextBuilder.isChained(ProfileEntry(guid, config))) {
            return AetherDelayTester.measure(context, guid, config, SettingsManager.getDelayTestUrl())
        }
        // CatNG: a DNS engine profile is measured through its engine alone, unless a subscription chains it.
        if (config.configType.isDnsEngine() && !CoreConfigContextBuilder.isChained(ProfileEntry(guid, config))) {
            return DnsDelayTester.measure(context, guid, config, SettingsManager.getDelayTestUrl())
        }
        // CatNG: a native UAC profile (Tor, PoW or Direct) is measured through its live engine session.
        if (config.configType.isUacEngine() && config.configType != EConfigType.UAC_XRAY &&
            !CoreConfigContextBuilder.isChained(ProfileEntry(guid, config))
        ) {
            return UacDelayTester.measure(context, config, SettingsManager.getDelayTestUrl())
        }

        val configResult = CoreConfigManager.getV2rayConfig4Speedtest(context, guid)
        if (!configResult.status) {
            return retFailure
        }
        val aether = configResult.aetherCore
        if (aether != null) {
            // The configuration reaches the internet through an Aether outbound, so it is measured behind
            // that core: the live session, or a test tunnel on the same port, which its Aether outbounds
            // dial either way, and which dials out through a hop of the chain, as the session's would.
            // Its own server is not probed: it is only reachable through that core.
            return AetherDelayTester.measureVia(context, guid, aether, configResult.content) { _, _ ->
                RealPingExecutionLimiter.run(config.configType) {
                    CoreNativeManager.measureOutboundDelay(configResult.content, SettingsManager.getDelayTestUrl(), batch)
                }
            }
        }
        val dns = configResult.dnsCore
        if (dns != null) {
            // CatNG: a configuration built on a DNS engine (a chain, a policy group or a subscription
            // chain around it) is measured through that engine: the live session, or a temporary engine
            // process on the DNS port, while the Xray configuration dials it.
            return DnsDelayTester.measureVia(context, guid, dns) { _, _ ->
                RealPingExecutionLimiter.run(config.configType) {
                    CoreNativeManager.measureOutboundDelay(configResult.content, SettingsManager.getDelayTestUrl(), batch)
                }
            }
        }
        if (!config.configType.isComplexType()
            && config.configType != EConfigType.HYSTERIA2
            && config.configType != EConfigType.WIREGUARD
            && config.alpn?.startsWith("h3") != true
            && config.server.isNotNullEmpty()
            && config.serverPort?.toIntOrNull() != null
        ) {
            val url = config.server.orEmpty()
            val port = config.serverPort.orEmpty().toInt()
            val tcpTime = SpeedtestManager.socketConnectTime(url, port, 1000)
            if (tcpTime <= -1L) {
                return retFailure
            }
        }

        return RealPingExecutionLimiter.run(config.configType) {
            CoreNativeManager.measureOutboundDelay(configResult.content, SettingsManager.getDelayTestUrl(), batch)
        }
    }

    private fun startTcping(guid: String): Long {
        val retFailure = -1L

        val config = MmkvManager.decodeServerConfig(guid) ?: return retFailure
        if (config.configType == EConfigType.AETHER) {
            return AetherDelayTester.reachability(config)
        }
        // A DNS engine exposes no TCP endpoint to probe; TCP ping reports it untested, as an Aether profile without one.
        if (config.configType.isDnsEngine()) {
            return AetherDelayTester.UNTESTED
        }
        if (config.configType.isUacEngine()) {
            return AetherDelayTester.UNTESTED
        }
        if (!config.configType.isComplexType()
            && config.configType != EConfigType.HYSTERIA2
            && config.configType != EConfigType.WIREGUARD
            && config.alpn?.split(',')?.all { it.trim().startsWith("h3") } != true
            && config.server.isNotNullEmpty()
            && config.serverPort?.toIntOrNull() != null
        ) {
            val url = config.server.orEmpty()
            val port = config.serverPort.orEmpty().toInt()
            val tcpTime = SpeedtestManager.socketConnectTime(url, port, 1000)

            return tcpTime
        }

        return retFailure
    }
}

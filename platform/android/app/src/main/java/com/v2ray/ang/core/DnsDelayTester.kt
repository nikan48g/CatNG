package com.v2ray.ang.core

import android.content.Context
import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.DnsEngine
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Measures the latency of a DNS engine profile. The engine's SOCKS listener appears only once it
 * has a working tunnel, so a fresh test may take longer than other profiles; it gets
 * [TEST_BUDGET_MS]. A test runs through the live session when that session runs the same core; it
 * is skipped while the session holds the DNS port with another core, and otherwise starts a
 * temporary engine process beside the session.
 */
object DnsDelayTester {

    /** Whole test budget, engine warm-up included. DNS engines scan resolvers before listening. */
    internal const val TEST_BUDGET_MS = 30_000L
    private const val POLL_INTERVAL_MS = 250L
    private const val PROBE_TIMEOUT_MS = 1000

    private val tunnels = Mutex()
    private val answers = SocksAnswers(PROBE_TIMEOUT_MS)

    internal enum class Route {
        ACTIVE_SESSION,
        NEW_TUNNEL,
        SKIP,
        NOT_READY,
    }

    /** The live session's DNS core as its process environment tells it, and whether its listener answers. */
    internal class LiveSession(val key: String?, val listening: Boolean)

    suspend fun measure(context: Context, guid: String, profile: ProfileItem, url: String): Long =
        measureVia(context, guid, DnsCore.of(profile)) { port, deadline ->
            AetherDelayTester.cancellableRequestDelay(port, url, deadline)
        }

    /**
     * Runs [probe] against [core]: the live session when it runs this core, otherwise a temporary
     * engine process on the DNS port while no session holds it. [probe] gets the DNS SOCKS port
     * and the deadline of the budget.
     */
    suspend fun measureVia(
        context: Context,
        guid: String,
        core: DnsCore,
        probe: suspend (port: Int, deadline: Long) -> Long,
    ): Long {
        val activeGuid = MmkvManager.getSelectServer()
        val session = withContext(Dispatchers.IO) { liveSession(context, activeGuid) }
        return when (route(guid, core, activeGuid, session)) {
            Route.ACTIVE_SESSION -> probe(core.port, deadlineAfter(TEST_BUDGET_MS))
            Route.NEW_TUNNEL -> tunnels.withLock { throughNewTunnel(context, guid, core, probe) }
            Route.SKIP -> {
                LogUtil.i(AppConfig.TAG, "DnsTest: left untested beside the live session that holds the DNS port, guid=$guid")
                AetherDelayTester.UNTESTED
            }

            Route.NOT_READY -> {
                LogUtil.i(AppConfig.TAG, "DnsTest: left untested, the live session engine is still connecting, guid=$guid")
                AetherDelayTester.UNTESTED
            }
        }
    }

    private fun liveSession(context: Context, activeGuid: String?): LiveSession? {
        val process = DnsCoreManager.sessionProcess(context)
        if (process != null) {
            return LiveSession(process.key, answersFor(DnsCoreManager.socksPort))
        }
        if (DnsCoreManager.canListProcesses()) return null
        val selected = activeGuid?.let(MmkvManager::decodeServerConfig)
            ?.takeIf { DnsEngine.fromConfigType(it.configType) != null } ?: return null
        return LiveSession(DnsCore.of(selected).key, answersFor(DnsCoreManager.socksPort))
    }

    private fun answersFor(port: Int): Boolean = answers.answers(port)

    /**
     * Where a test goes: through the live session when it runs this core, on a tunnel of its own
     * while no session holds the DNS port, and nowhere while the session holds it with another
     * core. While the session is still connecting, the running core is left untested.
     */
    internal fun route(guid: String, core: DnsCore, activeGuid: String?, session: LiveSession?): Route {
        if (session == null) return Route.NEW_TUNNEL
        val running = session.key?.let { it == core.key } ?: (guid == activeGuid)
        if (running) return if (session.listening) Route.ACTIVE_SESSION else Route.NOT_READY
        return Route.SKIP
    }

    private suspend fun throughNewTunnel(
        context: Context,
        guid: String,
        core: DnsCore,
        probe: suspend (port: Int, deadline: Long) -> Long,
    ): Long {
        val deadline = deadlineAfter(TEST_BUDGET_MS)
        return DnsCoreManager.withProcess(context, core) { output ->
            if (!awaitListening(core.port, output, deadline)) {
                LogUtil.w(AppConfig.TAG, "DnsTest: the engine did not come up, guid=$guid")
                return@withProcess -1L
            }
            val delay = probe(core.port, deadline)
            if (delay < 0) LogUtil.w(AppConfig.TAG, "DnsTest: no answer through the tunnel, guid=$guid")
            delay
        } ?: -1L
    }

    /**
     * Waits until the engine's SOCKS listener on [port] answers or the engine ends, within
     * [deadline]; false on timeout or exit.
     */
    internal suspend fun awaitListening(port: Int, output: ReceiveChannel<String>, deadline: Long): Boolean {
        while (System.nanoTime() < deadline) {
            if (output.isClosedForReceive) return false
            if (answers.answers(port)) return true
            delay(POLL_INTERVAL_MS)
        }
        return false
    }

    private fun deadlineAfter(ms: Long): Long = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(ms)
}

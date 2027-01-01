package com.v2ray.ang.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.util.concurrent.ThreadLocalRandom

/** Result of probing one resolver address from [ResolverScanner]. */
data class ResolverScanResult(
    val entry: String,
    val valid: Boolean,
    val latencyMs: Long,
    val reason: String? = null,
)

/**
 * Lightweight DNS resolver liveness check: sends an A query for a well-known name over UDP to
 * each resolver and keeps the ones that answer with a matching DNS response. Works on the
 * resolver list of the "New Resolver" page, like WhiteDNS's scan.
 */
object ResolverScanner {
    const val DEFAULT_CONCURRENCY = 24
    const val DEFAULT_TIMEOUT_MS = 1_500
    private const val PROBE_HOST = "www.cloudflare.com"

    suspend fun scan(
        entries: List<String>,
        concurrency: Int = DEFAULT_CONCURRENCY,
        timeoutMs: Int = DEFAULT_TIMEOUT_MS,
        onResult: (index: Int, ResolverScanResult) -> Unit = { _, _ -> },
        shouldStop: () -> Boolean = { false },
    ): List<ResolverScanResult> = coroutineScope {
        val gate = Semaphore(concurrency.coerceAtLeast(1))
        entries.mapIndexed { index, entry ->
            async(Dispatchers.IO) {
                if (shouldStop()) {
                    ResolverScanResult(entry, valid = false, latencyMs = 0, reason = "cancelled")
                } else {
                    gate.withPermit {
                        if (shouldStop()) {
                            ResolverScanResult(entry, valid = false, latencyMs = 0, reason = "cancelled")
                        } else {
                            val result = probe(entry, timeoutMs)
                            if (shouldStop()) {
                                ResolverScanResult(entry, valid = false, latencyMs = 0, reason = "cancelled")
                            } else {
                                onResult(index, result)
                                result
                            }
                        }
                    }
                }
            }
        }.awaitAll()
    }

    suspend fun probe(entry: String, timeoutMs: Int = DEFAULT_TIMEOUT_MS): ResolverScanResult {
        val trimmed = entry.trim()
        if (trimmed.contains('/')) {
            return ResolverScanResult(trimmed, valid = false, latencyMs = 0, reason = "range")
        }
        val target = parseTarget(trimmed)
            ?: return ResolverScanResult(trimmed, valid = false, latencyMs = 0, reason = "invalid")
        return try {
            val id = ThreadLocalRandom.current().nextInt(1, 0xFFFF)
            val query = buildQuery(id, PROBE_HOST)
            val socket = DatagramSocket()
            try {
                socket.soTimeout = timeoutMs
                socket.connect(target.first, target.second)
                val start = System.nanoTime()
                socket.send(DatagramPacket(query, query.size))
                val buffer = ByteArray(512)
                val response = DatagramPacket(buffer, buffer.size)
                socket.receive(response)
                val elapsed = (System.nanoTime() - start) / 1_000_000L
                val length = response.length
                val answerId = if (length >= 2) {
                    ((buffer[0].toInt() and 0xFF) shl 8) or (buffer[1].toInt() and 0xFF)
                } else -1
                val flags = if (length >= 4) ((buffer[2].toInt() and 0xFF) shl 8) or (buffer[3].toInt() and 0xFF) else 0
                val isResponse = (flags and 0x8000) != 0
                if (length >= 12 && answerId == id && isResponse) {
                    ResolverScanResult(trimmed, valid = true, latencyMs = elapsed)
                } else {
                    ResolverScanResult(trimmed, valid = false, latencyMs = elapsed, reason = "bad reply")
                }
            } finally {
                socket.close()
            }
        } catch (_: SocketTimeoutException) {
            ResolverScanResult(trimmed, valid = false, latencyMs = timeoutMs.toLong(), reason = "timeout")
        } catch (e: Exception) {
            ResolverScanResult(trimmed, valid = false, latencyMs = 0, reason = "error")
        }
    }

    private fun parseTarget(entry: String): Pair<InetAddress, Int>? {
        if (entry.isEmpty() || !DnsResolvers.isValid(entry)) return null
        val host: String
        val port: Int
        if (entry.startsWith('[')) {
            val close = entry.indexOf(']')
            if (close <= 1) return null
            host = entry.substring(1, close)
            val rest = entry.substring(close + 1)
            port = if (rest.isEmpty()) 53 else rest.removePrefix(":").toIntOrNull() ?: return null
        } else if (entry.count { it == ':' } == 1) {
            host = entry.substringBefore(':')
            port = entry.substringAfter(':').toIntOrNull() ?: return null
        } else {
            host = entry
            port = 53
        }
        val address = try {
            InetAddress.getByName(host)
        } catch (_: Exception) {
            return null
        }
        return address to port
    }

    private fun buildQuery(id: Int, name: String): ByteArray {
        val labels = name.split('.').filter { it.isNotEmpty() }
        val size = 12 + labels.sumOf { it.length + 1 } + 1 + 4
        val out = ByteArray(size)
        fun put(index: Int, value: Int) {
            out[index] = (value and 0xFF).toByte()
        }
        put(0, id ushr 8)
        put(1, id and 0xFF)
        put(2, 0x01) // standard query, recursion desired
        put(3, 0x00)
        put(4, 0x00)
        put(5, 0x01) // QDCOUNT = 1
        var offset = 12
        for (label in labels) {
            out[offset++] = label.length.toByte()
            for (ch in label) out[offset++] = ch.code.toByte()
        }
        out[offset++] = 0
        put(offset++, 0x00)
        put(offset++, 0x01) // QTYPE A
        put(offset++, 0x00)
        put(offset, 0x01) // QCLASS IN
        return out
    }
}

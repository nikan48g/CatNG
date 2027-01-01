package com.v2ray.ang.core

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import com.v2ray.ang.enums.DnsEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.mockito.Mockito
import java.io.File
import java.net.InetSocketAddress
import java.net.ServerSocket

class DnsCoreManagerTest {

    private fun process(ownerAlive: Boolean?, sessionMarked: Boolean?, key: String? = null) =
        DnsCoreManager.CoreProcess(1, listOf("/bin"), ownerAlive, sessionMarked, key)

    @Test
    fun `a process whose owner is gone is stale`() {
        assertTrue(DnsCoreManager.isStale(process(ownerAlive = false, sessionMarked = true)))
        assertFalse(DnsCoreManager.isStale(process(ownerAlive = true, sessionMarked = true)))
        assertFalse(DnsCoreManager.isStale(process(ownerAlive = null, sessionMarked = null)))
    }

    @Test
    fun `environment markers are parsed`() {
        val environ = listOf(
            "PATH=/system/bin",
            "${DnsCoreManager.OWNER_ENV}=4321",
            "${DnsCoreManager.SESSION_ENV}=1",
            "${DnsCoreManager.KEY_ENV}=abc123",
        )
        assertEquals(4321, DnsCoreManager.ownerPid(environ))
        assertTrue(DnsCoreManager.isSessionMarked(environ))
        assertEquals("abc123", DnsCoreManager.keyOf(environ))
        assertNull(DnsCoreManager.ownerPid(listOf("PATH=/")))
        assertFalse(DnsCoreManager.isSessionMarked(listOf("PATH=/")))
        assertNull(DnsCoreManager.keyOf(listOf("${DnsCoreManager.KEY_ENV}=")))
        assertNull(DnsCoreManager.ownerPid(null))
    }

    @Test
    fun `output priority follows engine error and warning lines`() {
        assertEquals(Log.ERROR, DnsCoreManager.outputPriority("Client startup failed: invalid ENCRYPTION_KEY"))
        assertEquals(Log.ERROR, DnsCoreManager.outputPriority("fatal error: fault"))
        assertEquals(Log.ERROR, DnsCoreManager.outputPriority("ERROR something"))
        assertEquals(Log.WARN, DnsCoreManager.outputPriority("WARN resolver slow"))
        assertEquals(Log.INFO, DnsCoreManager.outputPriority("Client Configuration Loaded"))
    }

    @Test
    fun `port free check detects a bound socket`() {
        val socket = ServerSocket()
        socket.reuseAddress = true
        socket.bind(InetSocketAddress("127.0.0.1", 0))
        val port = socket.localPort
        try {
            assertFalse(DnsCoreManager.isPortFree(port))
        } finally {
            socket.close()
        }
        assertTrue(DnsCoreManager.isPortFree(port))
    }

    @Test
    fun `paths follow the native library dir and app files dir`(@TempDir tempDir: File) {
        val context = Mockito.mock(Context::class.java)
        val info = ApplicationInfo().apply { nativeLibraryDir = File(tempDir, "lib").absolutePath }
        Mockito.`when`(context.applicationInfo).thenReturn(info)
        Mockito.`when`(context.filesDir).thenReturn(tempDir)

        assertEquals(File(info.nativeLibraryDir, "libstormdns_client.so"), DnsCoreManager.binary(context, DnsEngine.STORM))
        assertEquals(File(tempDir, "dns/soar"), DnsCoreManager.workDir(context, DnsEngine.SOAR))
        assertEquals(File(File(tempDir, "dns"), "soar-cache.txt").absolutePath, DnsCoreManager.soarCacheFile(context))
        assertEquals(10820, DnsCoreManager.socksPort)
    }
}

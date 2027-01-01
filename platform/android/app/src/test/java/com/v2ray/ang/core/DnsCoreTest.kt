package com.v2ray.ang.core

import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.DnsEngine
import com.v2ray.ang.enums.EConfigType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DnsCoreTest {

    private fun profile(
        type: EConfigType,
        domains: String = "example.com",
        key: String = "secret",
        remarks: String = "profile",
    ) = ProfileItem.create(type).apply {
        this.remarks = remarks
        dnsOptions = DnsProfileOptions(domains = domains, encryptionKey = key).normalized().toJson()
    }

    @Test
    fun `core normalizes options and names its files`() {
        val core = DnsCore.of(profile(EConfigType.STORMDNS))
        assertEquals(DnsEngine.STORM, core.engine)
        assertEquals("client_config.toml", core.configFileName)
        assertEquals("client_resolvers.txt", core.resolversFileName)
        assertEquals("example.com", core.options.domains)
        assertTrue(core.renderConfig().contains("ENCRYPTION_KEY = \"secret\""))
        assertTrue(core.renderResolvers()!!.contains("8.8.8.8"))

        val soar = DnsCore.of(profile(EConfigType.SOAR, key = "dGVzdA=="))
        assertEquals("soar_client.json", soar.configFileName)
        assertNull(soar.renderResolvers())
        assertTrue(soar.renderConfig().contains("\"listen\":\"127.0.0.1:10820\""))
    }

    @Test
    fun `key is stable for equal settings and changes with settings or port`() {
        val a = DnsCore.of(profile(EConfigType.STORMDNS, remarks = "one"))
        val b = DnsCore.of(profile(EConfigType.STORMDNS, remarks = "two"))
        val differentKey = DnsCore.of(
            ProfileItem.create(EConfigType.STORMDNS).apply {
                remarks = "different"
                dnsOptions = DnsProfileOptions(domains = "example.com", encryptionKey = "other").normalized().toJson()
            }
        )
        val differentPort = a.copy(port = 10821)
        val differentEngine = DnsCore.of(profile(EConfigType.MASTERDNS))
        assertEquals(a.key, b.key)
        assertNotEquals(a.key, differentKey.key)
        assertNotEquals(a.key, differentPort.key)
        assertNotEquals(a.key, differentEngine.key)
        // The key never carries the plain encryption key.
        assertTrue(!a.key.contains("secret"))
    }

    @Test
    fun `writeFiles writes config and resolvers into the work directory`(@TempDir tempDir: File) {
        val core = DnsCore.of(profile(EConfigType.COTTENDNS))
        val work = File(tempDir, "cottendns")
        core.writeFiles(work)
        assertTrue(File(work, "client_config.toml").readText().contains("TUNNEL_MODE = \"legacy\""))
        assertTrue(File(work, "client_resolvers.txt").readText().contains("8.8.8.8"))
        assertEquals(
            listOf(
                "-config", File(work, "client_config.toml").absolutePath,
                "-resolvers", File(work, "client_resolvers.txt").absolutePath,
            ),
            core.arguments(work),
        )

        val soar = DnsCore.of(profile(EConfigType.SOAR, key = "dGVzdA=="))
        soar.writeFiles(work, soarCacheFile = "cache.txt")
        assertTrue(File(work, "soar_client.json").readText().contains("\"zone\":\"example.com\""))
        assertEquals(listOf("--config", File(work, "soar_client.json").absolutePath), soar.arguments(work))
    }
}

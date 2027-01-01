package com.v2ray.ang.core

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.DnsEngine
import java.io.File
import java.security.MessageDigest

/**
 * The DNS engine core a configuration runs on: the engine, its normalized options and the
 * loopback SOCKS5 port its process listens on. Two cores with equal engine, options and port are
 * one core, which is how one process serves every outbound of a configuration.
 */
data class DnsCore(
    val engine: DnsEngine,
    val options: DnsProfileOptions,
    val port: Int = AppConfig.PORT_DNS_SOCKS.toInt(),
) {
    val configFileName: String get() = if (engine == DnsEngine.SOAR) "soar_client.json" else "client_config.toml"
    val resolversFileName: String get() = "client_resolvers.txt"

    /** The engine configuration file content; [soarCacheFile] is the wrapper's resolver cache path, if any. */
    fun renderConfig(soarCacheFile: String? = null): String =
        if (engine == DnsEngine.SOAR) DnsConfigRenderer.renderSoarJson(options, port, soarCacheFile)
        else DnsConfigRenderer.renderToml(engine, options, port)

    /** The resolver file content, null for Soar (its resolvers are part of the JSON configuration). */
    fun renderResolvers(): String? =
        if (engine == DnsEngine.SOAR) null else DnsConfigRenderer.renderResolvers(options)

    /** The process arguments; the configuration files have to be written into [workDir] first. */
    fun arguments(workDir: File): List<String> =
        if (engine == DnsEngine.SOAR) {
            listOf("--config", File(workDir, configFileName).absolutePath)
        } else {
            listOf("-config", File(workDir, configFileName).absolutePath, "-resolvers", File(workDir, resolversFileName).absolutePath)
        }

    /** Writes the engine configuration (and resolver file) into [workDir]. */
    fun writeFiles(workDir: File, soarCacheFile: String? = null) {
        workDir.mkdirs()
        File(workDir, configFileName).writeText(renderConfig(soarCacheFile), Charsets.UTF_8)
        renderResolvers()?.let { File(workDir, resolversFileName).writeText(it, Charsets.UTF_8) }
    }

    /**
     * Stable key of this core: changes whenever the engine, its settings or the port differ. It
     * never exposes the encryption key; the session process carries it in its environment so a
     * test can tell whether the live session runs this core.
     */
    val key: String by lazy {
        val config = if (engine == DnsEngine.SOAR) DnsConfigRenderer.renderSoarJson(options, port, KEY_CACHE_PLACEHOLDER)
        else DnsConfigRenderer.renderToml(engine, options, port)
        val resolvers = renderResolvers().orEmpty()
        sha256("${engine.name}\u0000$port\u0000$config\u0000$resolvers")
    }

    companion object {
        private const val KEY_CACHE_PLACEHOLDER = "cache.txt"

        fun of(profile: ProfileItem, port: Int = AppConfig.PORT_DNS_SOCKS.toInt()): DnsCore {
            val engine = requireNotNull(DnsEngine.fromConfigType(profile.configType)) {
                "Not a DNS engine profile: ${profile.configType}"
            }
            return DnsCore(engine, DnsProfileOptions.fromJson(profile.dnsOptions).withResolvedResolverList(), port)
        }

        private fun sha256(text: String): String =
            MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
    }
}

package com.v2ray.ang.core

import com.v2ray.ang.dto.UacProfileOptions
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.UacEngine
import java.security.MessageDigest

/** A native UAC engine profile (Tor, PoW or Direct) and the loopback SOCKS port it serves. */
data class UacCore(
    val engine: UacEngine,
    val options: UacProfileOptions,
    val port: Int = UacCoreManager.socksPort,
) {
    init {
        require(engine.usesNativeCore) { "Not a native UAC engine: $engine" }
    }

    val key: String by lazy {
        val text = "${engine.name}\u0000$port\u0000${options.normalized().toJson()}"
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    companion object {
        fun of(profile: ProfileItem, port: Int = UacCoreManager.socksPort): UacCore {
            val engine = requireNotNull(UacEngine.fromConfigType(profile.configType)) {
                "Not a UAC profile: ${profile.configType}"
            }
            require(engine.usesNativeCore) { "UAC Xray has no native core" }
            return UacCore(engine, UacProfileOptions.fromJson(profile.uacOptions), port)
        }
    }
}

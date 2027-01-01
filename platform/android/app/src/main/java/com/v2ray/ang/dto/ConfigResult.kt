package com.v2ray.ang.dto

import com.v2ray.ang.core.AetherCore
import com.v2ray.ang.core.DnsCore
import com.v2ray.ang.core.UacCore

data class ConfigResult(
    var status: Boolean,
    var guid: String? = null,
    var content: String = "",
    var errorMessage: String = "",
    /** True when [errorMessage] is a localized resource string meant for the screen. */
    var localizedError: Boolean = false,
    /** The Aether core the configuration runs on, when it has an Aether outbound; the daemon starts it. */
    var aetherCore: AetherCore? = null,
    /** CatNG: the DNS engine core the configuration runs on, when it has a DNS engine outbound; the daemon starts it. */
    var dnsCore: DnsCore? = null,
    /** CatNG: the native UAC engine core (Tor, PoW or Direct) the daemon starts; null for Xray. */
    var uacCore: UacCore? = null,
)

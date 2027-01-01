package com.v2ray.ang.enums

import com.v2ray.ang.AppConfig

/** The four UAC engines. XRAY runs through the app's Xray core; the other three use UAC native cores. */
enum class UacEngine(
    val configType: EConfigType,
    val scheme: String,
    val title: String,
    val usesNativeCore: Boolean,
    val logTag: String,
) {
    XRAY(EConfigType.UAC_XRAY, AppConfig.UAC_XRAY, "UAC Xray", false, "uac-xray"),
    TOR(EConfigType.UAC_TOR, AppConfig.UAC_TOR, "UAC Tor", true, "uac-tor"),
    POW(EConfigType.UAC_POW, AppConfig.UAC_POW, "UAC PoW", true, "uac-pow"),
    DIRECT(EConfigType.UAC_DIRECT, AppConfig.UAC_DIRECT, "UAC Direct", true, "uac-direct");

    companion object {
        fun fromConfigType(type: EConfigType?): UacEngine? = entries.firstOrNull { it.configType == type }
        fun fromScheme(scheme: String?): UacEngine? {
            val normalized = scheme?.trim()?.trimEnd(':', '/')?.lowercase() ?: return null
            return entries.firstOrNull { it.scheme.trimEnd(':', '/').lowercase() == normalized }
        }
    }
}

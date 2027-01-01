package com.v2ray.ang.core

import com.v2ray.ang.dto.CoreConfigContext
import com.v2ray.ang.dto.UacProfileOptions
import com.v2ray.ang.enums.CoreResolvedType
import com.v2ray.ang.enums.UacEngine

/** The native UAC engine a configuration needs, if any. One UAC native core runs at a time. */
sealed interface UacDependency {
    data object None : UacDependency
    data class Single(val core: UacCore) : UacDependency
    data object Conflicting : UacDependency
    data class TwoUacHops(val chainTag: String) : UacDependency
    data class Invalid(val profile: String, val problem: String) : UacDependency

    companion object {
        fun of(outbounds: List<CoreConfigContext.ResolvedOutbound>): UacDependency {
            var found: UacCore? = null
            for (outbound in outbounds) {
                val profiles = outbound.resolvedEntries.map { it.profile }
                val chained = outbound.resolvedType == CoreResolvedType.PROXYCHAIN
                if (chained && profiles.count { UacEngine.fromConfigType(it.configType)?.usesNativeCore == true } > 1) {
                    return TwoUacHops(outbound.tag)
                }
                for (profile in profiles) {
                    val engine = UacEngine.fromConfigType(profile.configType) ?: continue
                    val options = UacProfileOptions.fromJson(profile.uacOptions)
                    if (engine == UacEngine.XRAY) {
                        if (UacXraySource.parseUri(options.xrayUri) == null) {
                            return Invalid(profile.remarks, "no resolved vless/trojan config")
                        }
                        continue
                    }
                    val core = UacCore(engine, options)
                    if (found == null) {
                        found = core
                    } else if (core != found) {
                        return Conflicting
                    }
                }
            }
            return found?.let(::Single) ?: None
        }
    }
}

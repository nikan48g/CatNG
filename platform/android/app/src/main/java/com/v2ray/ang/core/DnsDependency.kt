package com.v2ray.ang.core

import com.v2ray.ang.dto.CoreConfigContext
import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.enums.CoreResolvedType
import com.v2ray.ang.enums.DnsEngine

/**
 * The DNS engine core a configuration runs on. Every DNS profile outbound is a SOCKS connection
 * to the one engine process the daemon starts on [DnsCoreManager.socksPort]; one core serves one
 * profile's settings, so a configuration may use one distinct DNS core, whether as the selected
 * profile, a hop of a chain, a routing target or a policy-group member.
 */
sealed interface DnsDependency {

    /** No DNS engine outbound anywhere in the configuration. */
    data object None : DnsDependency

    /** Exactly one DNS core; the daemon starts it and the DNS outbounds dial its port. */
    data class Single(val core: DnsCore) : DnsDependency

    /** DNS profiles with different settings, which one core cannot serve. */
    data object Conflicting : DnsDependency

    /** A proxy chain with more than one DNS profile. */
    data class TwoDnsHops(val chainTag: String) : DnsDependency

    /** A DNS profile that fails validation (incomplete or invalid settings). */
    data class Invalid(val profile: String, val problem: DnsValidationProblem) : DnsDependency

    companion object {
        /**
         * [outbounds] are the resolved outbounds of a configuration. A chain's profiles are in
         * reverse dial order: the first is the exit, the last is the entry hop.
         */
        fun of(outbounds: List<CoreConfigContext.ResolvedOutbound>): DnsDependency {
            var found: DnsCore? = null
            for (outbound in outbounds) {
                val profiles = outbound.resolvedEntries.map { it.profile }
                val chained = outbound.resolvedType == CoreResolvedType.PROXYCHAIN
                if (chained && profiles.count { DnsEngine.fromConfigType(it.configType) != null } > 1) {
                    return TwoDnsHops(outbound.tag)
                }
                for (profile in profiles) {
                    val engine = DnsEngine.fromConfigType(profile.configType) ?: continue
                    val raw = DnsProfileOptions.fromJson(profile.dnsOptions, normalize = false).withResolvedResolverList()
                    DnsProfileValidator.validate(engine, profile.remarks, raw).firstOrNull()?.let {
                        return Invalid(profile.remarks, it)
                    }
                    val core = DnsCore(engine, raw.normalized())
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

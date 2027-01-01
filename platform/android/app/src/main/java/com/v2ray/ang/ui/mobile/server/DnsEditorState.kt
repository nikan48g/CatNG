package com.v2ray.ang.ui.mobile.server

import android.content.Context
import androidx.annotation.StringRes
import com.v2ray.ang.R
import com.v2ray.ang.core.DnsField
import com.v2ray.ang.core.DnsProblemKind
import com.v2ray.ang.core.DnsProfileValidator
import com.v2ray.ang.core.DnsResolvers
import com.v2ray.ang.core.DnsValidationProblem
import com.v2ray.ang.dto.CottenMaxOptions
import com.v2ray.ang.dto.CottenOptions
import com.v2ray.ang.dto.DnsOptionValues
import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.dto.SoarOptions
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.DnsEngine
import com.v2ray.ang.util.JsonUtil

/**
 * CatNG: form state of the DNS engine editor. Numeric fields stay as text while editing so a
 * typo is reported on save instead of silently replaced; [toOptions] parses them and the
 * validator reports every range and cross-field problem.
 */
data class DnsEditorState(
    val remarks: String = "",
    val domains: String = "",
    val encryptionKey: String = "",
    val encryptionMethod: Int = 1,
    val resolvers: String = "",
    /** Selected [com.v2ray.ang.core.ResolverList] id; blank means inline [resolvers] / [soarResolvers]. */
    val resolverListId: String = "",
    // CottenDNS
    val configPreset: String = "default",
    val tunnelMode: String = "legacy",
    val transport: String = "preset",
    val ipMode: String = "auto",
    val queryTypes: String = "",
    val qnameLabelLength: String = "",
    val rateLimitEnabled: Boolean = true,
    val queryRateLimit: String = "0",
    val queryRateScope: String = "total",
    val queryRateBurst: String = "1",
    val timingMask: String = "off",
    val backgroundScanParallelism: String = "1",
    val resolverTlsServerName: String = "",
    val resolverTlsPin: String = "",
    val resolverDotPort: String = "853",
    val resolverDohPort: String = "443",
    val resolverDohPath: String = "/dns-query",
    // CottenMax
    val holdMs: String = "500",
    val fecDownloadEnabled: Boolean = false,
    val fecDataShards: String = "4",
    val fecParityShards: String = "1",
    val failoverAfterMs: String = "3000",
    val safeQName: String = "101",
    val maxQName: String = "253",
    val maxAnswer: String = "1232",
    val maxPathWindow: String = "256",
    val maxInflight: String = "256",
    val qnameLossGuard: Boolean = false,
    val sessionIdleMs: String = "90000",
    val standbyDomains: String = "",
    val discoveryEnabled: Boolean = false,
    val discoveryCountry: String = "",
    val discoveryCandidates: String = "",
    val discoveryWant: String = "16",
    val discoveryConcurrency: String = "16",
    val discoveryPaceMs: String = "20",
    val discoverySampleRanges: String = "0",
    val discoveryNetworkId: String = "",
    val discoveryCacheEnabled: Boolean = false,
    val dnsPaddingBlockSize: String = "0",
    val labelCountJitter: Boolean = false,
    val http3Fallback: Boolean = false,
    // Soar
    val soarTransport: String = "auto",
    val soarDiscovery: Boolean = true,
    val soarCountry: String = "IR",
    val soarDiscoveryWant: String = "2",
    val soarDiscoveryConcurrency: String = "2",
    val soarDiscoveryPaceMs: String = "1000",
    val soarDiscoveryCandidates: String = "",
    val soarDiscoverySampleRanges: String = "0",
    val soarDiscoveryCache: Boolean = true,
    val soarResolvers: String = "",
    val soarSafeQName: String = "101",
    val soarMaxQName: String = "253",
    val soarMaxAnswer: String = "1232",
    val soarHoldMs: String = "500",
    val soarMaxInflight: String = "128",
    val soarMaxPathWindow: String = "32",
    val soarMaxStreams: String = "128",
    val soarStreamWindowKiB: String = "256",
    val soarSendBufferKiB: String = "64",
    val soarSessionIdleSeconds: String = "90",
    val soarDialTimeoutSeconds: String = "90",
) {
    fun toOptions(engine: DnsEngine, problems: MutableList<DnsValidationProblem>): DnsProfileOptions {
        fun int(text: String, field: DnsField): Int {
            val value = text.trim().toIntOrNull()
            if (value == null) {
                problems += DnsValidationProblem(field, DnsProblemKind.NUMBER_INVALID)
                return 0
            }
            return value
        }
        if (engine == DnsEngine.SOAR) {
            val soar = SoarOptions(
                transport = soarTransport,
                discovery = soarDiscovery,
                country = soarCountry.trim(),
                discoveryWant = int(soarDiscoveryWant, DnsField.SOAR_DISCOVERY_WANT),
                discoveryConcurrency = int(soarDiscoveryConcurrency, DnsField.SOAR_DISCOVERY_CONCURRENCY),
                discoveryPaceMs = int(soarDiscoveryPaceMs, DnsField.SOAR_DISCOVERY_PACE),
                discoveryCandidates = soarDiscoveryCandidates.trim(),
                discoverySampleRanges = int(soarDiscoverySampleRanges, DnsField.SOAR_DISCOVERY_SAMPLE),
                discoveryCache = soarDiscoveryCache,
                resolvers = if (resolverListId.isBlank()) soarResolvers.trim() else "",
                safeQName = int(soarSafeQName, DnsField.SOAR_SAFE_QNAME),
                maxQName = int(soarMaxQName, DnsField.SOAR_MAX_QNAME),
                maxAnswer = int(soarMaxAnswer, DnsField.SOAR_MAX_ANSWER),
                holdMs = int(soarHoldMs, DnsField.SOAR_HOLD),
                maxInflight = int(soarMaxInflight, DnsField.SOAR_MAX_INFLIGHT),
                maxPathWindow = int(soarMaxPathWindow, DnsField.SOAR_MAX_PATH_WINDOW),
                maxStreams = int(soarMaxStreams, DnsField.SOAR_MAX_STREAMS),
                streamWindowKiB = int(soarStreamWindowKiB, DnsField.SOAR_STREAM_WINDOW),
                sendBufferKiB = int(soarSendBufferKiB, DnsField.SOAR_SEND_BUFFER),
                sessionIdleSeconds = int(soarSessionIdleSeconds, DnsField.SOAR_SESSION_IDLE),
                dialTimeoutSeconds = int(soarDialTimeoutSeconds, DnsField.SOAR_DIAL_TIMEOUT),
            )
            return DnsProfileOptions(
                domains = domains.trim(),
                encryptionKey = encryptionKey.trim(),
                encryptionMethod = 1,
                resolvers = "",
                resolverListId = resolverListId.trim(),
                cotten = CottenOptions(),
                soar = soar,
            )
        }
        val cotten = if (engine == DnsEngine.COTTEN) {
            val max = if (tunnelMode == "cottenmax") CottenMaxOptions(
                holdMs = int(holdMs, DnsField.COTTEN_MAX_HOLD),
                fecDownloadEnabled = fecDownloadEnabled,
                fecDataShards = int(fecDataShards, DnsField.COTTEN_MAX_FEC_DATA),
                fecParityShards = int(fecParityShards, DnsField.COTTEN_MAX_FEC_PARITY),
                failoverAfterMs = int(failoverAfterMs, DnsField.COTTEN_MAX_FAILOVER),
                safeQName = int(safeQName, DnsField.COTTEN_MAX_SAFE_QNAME),
                maxQName = int(maxQName, DnsField.COTTEN_MAX_QNAME),
                maxAnswer = int(maxAnswer, DnsField.COTTEN_MAX_ANSWER),
                maxPathWindow = int(maxPathWindow, DnsField.COTTEN_MAX_PATH_WINDOW),
                maxInflight = int(maxInflight, DnsField.COTTEN_MAX_INFLIGHT),
                qnameLossGuard = qnameLossGuard,
                sessionIdleMs = int(sessionIdleMs, DnsField.COTTEN_MAX_SESSION_IDLE),
                standbyDomains = standbyDomains.trim(),
                discoveryEnabled = discoveryEnabled,
                discoveryCountry = discoveryCountry.trim(),
                discoveryCandidates = discoveryCandidates.trim(),
                discoveryWant = int(discoveryWant, DnsField.COTTEN_MAX_DISCOVERY_WANT),
                discoveryConcurrency = int(discoveryConcurrency, DnsField.COTTEN_MAX_DISCOVERY_CONCURRENCY),
                discoveryPaceMs = int(discoveryPaceMs, DnsField.COTTEN_MAX_DISCOVERY_PACE),
                discoverySampleRanges = int(discoverySampleRanges, DnsField.COTTEN_MAX_DISCOVERY_SAMPLE),
                discoveryNetworkId = discoveryNetworkId.trim(),
                discoveryCacheEnabled = discoveryCacheEnabled,
                dnsPaddingBlockSize = int(dnsPaddingBlockSize, DnsField.COTTEN_MAX_DNS_PADDING),
                labelCountJitter = labelCountJitter,
                http3Fallback = http3Fallback,
            ) else CottenMaxOptions()
            val encrypted = transport in DnsOptionValues.encryptedTransports
            CottenOptions(
                configPreset = configPreset,
                tunnelMode = tunnelMode,
                transport = transport,
                ipMode = ipMode,
                queryTypes = queryTypes,
                qnameLabelLength = if (qnameLabelLength.trim().isEmpty()) 0 else int(qnameLabelLength, DnsField.COTTEN_QNAME_LABEL_LENGTH),
                rateLimitEnabled = rateLimitEnabled,
                queryRateLimit = int(queryRateLimit, DnsField.COTTEN_RATE_LIMIT),
                queryRateScope = queryRateScope,
                queryRateBurst = int(queryRateBurst, DnsField.COTTEN_RATE_BURST),
                timingJitter = when (timingMask) {
                    "light" -> 0.15
                    "strong" -> 0.35
                    else -> 0.0
                },
                backgroundScanParallelism = int(backgroundScanParallelism, DnsField.COTTEN_BG_PARALLELISM),
                resolverTlsServerName = resolverTlsServerName.trim(),
                resolverTlsPin = resolverTlsPin.trim(),
                resolverDotPort = if (encrypted) int(resolverDotPort, DnsField.COTTEN_DOT_PORT) else CottenOptions().resolverDotPort,
                resolverDohPort = if (encrypted) int(resolverDohPort, DnsField.COTTEN_DOH_PORT) else CottenOptions().resolverDohPort,
                resolverDohPath = resolverDohPath.trim(),
                max = max,
            )
        } else CottenOptions()
        return DnsProfileOptions(
            domains = domains.trim(),
            encryptionKey = encryptionKey.trim(),
            encryptionMethod = encryptionMethod,
            resolvers = if (resolverListId.isBlank()) resolvers.trim() else "",
            resolverListId = resolverListId.trim(),
            cotten = cotten,
            soar = SoarOptions(),
        )
    }

    fun toProfile(initialConfig: ProfileItem, engine: DnsEngine, options: DnsProfileOptions): ProfileItem {
        val normalized = options.normalized()
        val entries = DnsProfileOptions.normalizeDomains(normalized.domains)
        return initialConfig.copy(
            configType = engine.configType,
            remarks = remarks.trim(),
            server = entries.firstOrNull(),
            serverPort = null,
            dnsOptions = normalized.toJson(),
        )
    }

    companion object {
        fun fromProfile(profile: ProfileItem): DnsEditorState {
            val isNew = profile.dnsOptions.isNullOrBlank()
            val options = DnsProfileOptions.fromJson(profile.dnsOptions, normalize = false)
            val c = options.cotten
            val m = c.max
            val s = options.soar
            return DnsEditorState(
                remarks = profile.remarks,
                domains = DnsProfileOptions.normalizeDomains(options.domains).joinToString(", "),
                encryptionKey = options.encryptionKey,
                encryptionMethod = options.encryptionMethod,
                resolvers = if (isNew) "" else DnsResolvers.parse(options.resolvers).joinToString("\n"),
                resolverListId = if (isNew) com.v2ray.ang.core.ResolverListStore.DEFAULT_ID else options.resolverListId,
                configPreset = c.configPreset,
                tunnelMode = c.tunnelMode,
                transport = c.transport,
                ipMode = c.ipMode,
                queryTypes = c.queryTypes,
                qnameLabelLength = if (c.qnameLabelLength > 0) c.qnameLabelLength.toString() else "",
                rateLimitEnabled = c.rateLimitEnabled,
                queryRateLimit = c.queryRateLimit.toString(),
                queryRateScope = c.queryRateScope,
                queryRateBurst = c.queryRateBurst.toString(),
                timingMask = when {
                    c.timingJitter <= 0.0 -> "off"
                    c.timingJitter <= 0.2 -> "light"
                    else -> "strong"
                },
                backgroundScanParallelism = c.backgroundScanParallelism.toString(),
                resolverTlsServerName = c.resolverTlsServerName,
                resolverTlsPin = c.resolverTlsPin,
                resolverDotPort = c.resolverDotPort.toString(),
                resolverDohPort = c.resolverDohPort.toString(),
                resolverDohPath = c.resolverDohPath,
                holdMs = m.holdMs.toString(),
                fecDownloadEnabled = m.fecDownloadEnabled,
                fecDataShards = m.fecDataShards.toString(),
                fecParityShards = m.fecParityShards.toString(),
                failoverAfterMs = m.failoverAfterMs.toString(),
                safeQName = m.safeQName.toString(),
                maxQName = m.maxQName.toString(),
                maxAnswer = m.maxAnswer.toString(),
                maxPathWindow = m.maxPathWindow.toString(),
                maxInflight = m.maxInflight.toString(),
                qnameLossGuard = m.qnameLossGuard,
                sessionIdleMs = m.sessionIdleMs.toString(),
                standbyDomains = m.standbyDomains,
                discoveryEnabled = m.discoveryEnabled,
                discoveryCountry = m.discoveryCountry,
                discoveryCandidates = m.discoveryCandidates,
                discoveryWant = m.discoveryWant.toString(),
                discoveryConcurrency = m.discoveryConcurrency.toString(),
                discoveryPaceMs = m.discoveryPaceMs.toString(),
                discoverySampleRanges = m.discoverySampleRanges.toString(),
                discoveryNetworkId = m.discoveryNetworkId,
                discoveryCacheEnabled = m.discoveryCacheEnabled,
                dnsPaddingBlockSize = m.dnsPaddingBlockSize.toString(),
                labelCountJitter = m.labelCountJitter,
                http3Fallback = m.http3Fallback,
                soarTransport = s.transport,
                soarDiscovery = s.discovery,
                soarCountry = s.country,
                soarDiscoveryWant = s.discoveryWant.toString(),
                soarDiscoveryConcurrency = s.discoveryConcurrency.toString(),
                soarDiscoveryPaceMs = s.discoveryPaceMs.toString(),
                soarDiscoveryCandidates = s.discoveryCandidates,
                soarDiscoverySampleRanges = s.discoverySampleRanges.toString(),
                soarDiscoveryCache = s.discoveryCache,
                soarResolvers = DnsResolvers.parse(s.resolvers).joinToString("\n"),
                soarSafeQName = s.safeQName.toString(),
                soarMaxQName = s.maxQName.toString(),
                soarMaxAnswer = s.maxAnswer.toString(),
                soarHoldMs = s.holdMs.toString(),
                soarMaxInflight = s.maxInflight.toString(),
                soarMaxPathWindow = s.maxPathWindow.toString(),
                soarMaxStreams = s.maxStreams.toString(),
                soarStreamWindowKiB = s.streamWindowKiB.toString(),
                soarSendBufferKiB = s.sendBufferKiB.toString(),
                soarSessionIdleSeconds = s.sessionIdleSeconds.toString(),
                soarDialTimeoutSeconds = s.dialTimeoutSeconds.toString(),
            )
        }

        val Saver = androidx.compose.runtime.saveable.listSaver<DnsEditorState, String>(
            save = { listOf(JsonUtil.toJson(it)) },
            restore = { JsonUtil.fromJson(it.first(), DnsEditorState::class.java) ?: DnsEditorState() },
        )
    }
}

@StringRes
fun DnsField.labelRes(): Int = when (this) {
    DnsField.NAME -> R.string.dns_lab_name
    DnsField.DOMAINS -> R.string.dns_lab_domains
    DnsField.ENCRYPTION_KEY -> R.string.dns_lab_key
    DnsField.ENCRYPTION_METHOD -> R.string.dns_lab_method
    DnsField.RESOLVERS -> R.string.dns_lab_resolvers
    DnsField.ZONE -> R.string.dns_lab_zone
    DnsField.PUBLIC_KEY -> R.string.dns_lab_public_key
    DnsField.SOAR_TRANSPORT -> R.string.dns_lab_soar_transport
    DnsField.COTTEN_PRESET -> R.string.dns_lab_preset
    DnsField.COTTEN_TUNNEL_MODE -> R.string.dns_lab_tunnel_mode
    DnsField.COTTEN_TRANSPORT -> R.string.dns_lab_transport
    DnsField.COTTEN_IP_MODE -> R.string.dns_lab_ip_mode
    DnsField.COTTEN_QUERY_TYPES -> R.string.dns_lab_query_types
    DnsField.COTTEN_QNAME_LABEL_LENGTH -> R.string.dns_lab_qname_label_length
    DnsField.COTTEN_RATE_LIMIT -> R.string.dns_lab_rate_limit
    DnsField.COTTEN_RATE_SCOPE -> R.string.dns_lab_rate_scope
    DnsField.COTTEN_RATE_BURST -> R.string.dns_lab_rate_burst
    DnsField.COTTEN_TIMING_JITTER -> R.string.dns_lab_timing_mask
    DnsField.COTTEN_BG_PARALLELISM -> R.string.dns_lab_bg_parallelism
    DnsField.COTTEN_DOT_PORT -> R.string.dns_lab_dot_port
    DnsField.COTTEN_DOH_PORT -> R.string.dns_lab_doh_port
    DnsField.COTTEN_DOH_PATH -> R.string.dns_lab_doh_path
    DnsField.COTTEN_STANDBY_DOMAINS -> R.string.dns_lab_standby_domains
    DnsField.COTTEN_MAX_HOLD -> R.string.dns_lab_hold_ms
    DnsField.COTTEN_MAX_FEC_DATA -> R.string.dns_lab_fec_data
    DnsField.COTTEN_MAX_FEC_PARITY -> R.string.dns_lab_fec_parity
    DnsField.COTTEN_MAX_FAILOVER -> R.string.dns_lab_failover_ms
    DnsField.COTTEN_MAX_SAFE_QNAME -> R.string.dns_lab_safe_qname
    DnsField.COTTEN_MAX_QNAME -> R.string.dns_lab_max_qname
    DnsField.COTTEN_MAX_ANSWER -> R.string.dns_lab_max_answer
    DnsField.COTTEN_MAX_PATH_WINDOW -> R.string.dns_lab_max_path_window
    DnsField.COTTEN_MAX_INFLIGHT -> R.string.dns_lab_max_inflight
    DnsField.COTTEN_MAX_SESSION_IDLE -> R.string.dns_lab_session_idle_ms
    DnsField.COTTEN_MAX_DISCOVERY_COUNTRY -> R.string.dns_lab_discovery_country
    DnsField.COTTEN_MAX_DISCOVERY_CANDIDATES -> R.string.dns_lab_discovery_candidates
    DnsField.COTTEN_MAX_DISCOVERY_WANT -> R.string.dns_lab_discovery_want
    DnsField.COTTEN_MAX_DISCOVERY_CONCURRENCY -> R.string.dns_lab_discovery_concurrency
    DnsField.COTTEN_MAX_DISCOVERY_PACE -> R.string.dns_lab_discovery_pace
    DnsField.COTTEN_MAX_DISCOVERY_SAMPLE -> R.string.dns_lab_discovery_sample
    DnsField.COTTEN_MAX_DISCOVERY_NETWORK_ID -> R.string.dns_lab_discovery_network_id
    DnsField.COTTEN_MAX_DNS_PADDING -> R.string.dns_lab_dns_padding
    DnsField.SOAR_RESOLVERS -> R.string.dns_lab_resolvers
    DnsField.SOAR_DISCOVERY_CANDIDATES -> R.string.dns_lab_discovery_candidates
    DnsField.SOAR_COUNTRY -> R.string.dns_lab_discovery_country
    DnsField.SOAR_DISCOVERY_WANT -> R.string.dns_lab_discovery_want
    DnsField.SOAR_DISCOVERY_CONCURRENCY -> R.string.dns_lab_discovery_concurrency
    DnsField.SOAR_DISCOVERY_PACE -> R.string.dns_lab_discovery_pace
    DnsField.SOAR_DISCOVERY_SAMPLE -> R.string.dns_lab_discovery_sample
    DnsField.SOAR_SAFE_QNAME -> R.string.dns_lab_safe_qname
    DnsField.SOAR_MAX_QNAME -> R.string.dns_lab_max_qname
    DnsField.SOAR_MAX_ANSWER -> R.string.dns_lab_max_answer
    DnsField.SOAR_HOLD -> R.string.dns_lab_hold_ms
    DnsField.SOAR_MAX_INFLIGHT -> R.string.dns_lab_max_inflight
    DnsField.SOAR_MAX_PATH_WINDOW -> R.string.dns_lab_max_path_window
    DnsField.SOAR_MAX_STREAMS -> R.string.dns_lab_soar_max_streams
    DnsField.SOAR_STREAM_WINDOW -> R.string.dns_lab_soar_stream_window
    DnsField.SOAR_SEND_BUFFER -> R.string.dns_lab_soar_send_buffer
    DnsField.SOAR_SESSION_IDLE -> R.string.dns_lab_soar_session_idle
    DnsField.SOAR_DIAL_TIMEOUT -> R.string.dns_lab_soar_dial_timeout
}

fun DnsValidationProblem.message(context: Context): String {
    val label = context.getString(field.labelRes())
    return when (kind) {
        DnsProblemKind.NAME_REQUIRED -> context.getString(R.string.dns_error_name_required)
        DnsProblemKind.DOMAIN_REQUIRED -> context.getString(R.string.dns_error_domain_required)
        DnsProblemKind.DOMAIN_INVALID -> context.getString(R.string.dns_error_domain_invalid, arg.orEmpty())
        DnsProblemKind.DOMAIN_COUNT -> context.getString(R.string.dns_error_domain_count, max ?: 8)
        DnsProblemKind.KEY_REQUIRED -> context.getString(R.string.dns_error_key_required)
        DnsProblemKind.METHOD_INVALID -> context.getString(R.string.dns_error_method_invalid)
        DnsProblemKind.RESOLVER_INVALID -> context.getString(R.string.dns_error_resolver_invalid, arg.orEmpty())
        DnsProblemKind.SINGLE_ZONE_REQUIRED -> context.getString(R.string.dns_error_single_zone)
        DnsProblemKind.ZONE_INVALID -> context.getString(R.string.dns_error_zone_invalid)
        DnsProblemKind.ZONE_TOO_LONG -> context.getString(R.string.dns_error_zone_too_long)
        DnsProblemKind.PUBLIC_KEY_REQUIRED -> context.getString(R.string.dns_error_public_key_required)
        DnsProblemKind.PUBLIC_KEY_INVALID -> context.getString(R.string.dns_error_public_key_invalid)
        DnsProblemKind.DISCOVERY_OR_RESOLVER_REQUIRED -> context.getString(R.string.dns_error_discovery_or_resolver)
        DnsProblemKind.COUNTRY_INVALID -> context.getString(R.string.dns_error_country)
        DnsProblemKind.PRESET_INVALID, DnsProblemKind.MODE_INVALID, DnsProblemKind.OPTION_INVALID ->
            context.getString(R.string.dns_error_option_invalid)

        DnsProblemKind.NUMBER_INVALID -> context.getString(R.string.dns_error_number_invalid, label)
        DnsProblemKind.RANGE -> context.getString(R.string.dns_error_range, label, min ?: 0, max ?: 0)
        DnsProblemKind.TOO_LONG -> context.getString(R.string.dns_error_too_long, label, max ?: 0)
        DnsProblemKind.HOLD_STEP -> context.getString(R.string.dns_error_hold_step)
        DnsProblemKind.MAX_QNAME_TOO_SMALL -> context.getString(R.string.dns_error_max_qname)
        DnsProblemKind.RATE_LIMIT_UNSUPPORTED -> context.getString(R.string.dns_error_rate_limit_max)
        DnsProblemKind.PADDING_NEEDS_ENCRYPTED_TRANSPORT -> context.getString(R.string.dns_error_padding_tls)
        DnsProblemKind.FEC_RANGE -> context.getString(R.string.dns_error_fec_range, min ?: 0, max ?: 0)
    }
}

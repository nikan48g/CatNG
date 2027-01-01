package com.v2ray.ang.core

import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.dto.DnsOptionValues
import com.v2ray.ang.enums.DnsEngine
import java.util.Base64
import java.util.Locale

/** Fields referenced by [DnsValidationProblem]; the editors highlight the matching input. */
enum class DnsField {
    NAME,
    DOMAINS,
    ENCRYPTION_KEY,
    ENCRYPTION_METHOD,
    RESOLVERS,
    ZONE,
    PUBLIC_KEY,
    SOAR_TRANSPORT,
    COTTEN_PRESET,
    COTTEN_TUNNEL_MODE,
    COTTEN_TRANSPORT,
    COTTEN_IP_MODE,
    COTTEN_QUERY_TYPES,
    COTTEN_QNAME_LABEL_LENGTH,
    COTTEN_RATE_LIMIT,
    COTTEN_RATE_SCOPE,
    COTTEN_RATE_BURST,
    COTTEN_TIMING_JITTER,
    COTTEN_BG_PARALLELISM,
    COTTEN_DOT_PORT,
    COTTEN_DOH_PORT,
    COTTEN_DOH_PATH,
    COTTEN_STANDBY_DOMAINS,
    COTTEN_MAX_HOLD,
    COTTEN_MAX_FEC_DATA,
    COTTEN_MAX_FEC_PARITY,
    COTTEN_MAX_FAILOVER,
    COTTEN_MAX_SAFE_QNAME,
    COTTEN_MAX_QNAME,
    COTTEN_MAX_ANSWER,
    COTTEN_MAX_PATH_WINDOW,
    COTTEN_MAX_INFLIGHT,
    COTTEN_MAX_SESSION_IDLE,
    COTTEN_MAX_DISCOVERY_COUNTRY,
    COTTEN_MAX_DISCOVERY_CANDIDATES,
    COTTEN_MAX_DISCOVERY_WANT,
    COTTEN_MAX_DISCOVERY_CONCURRENCY,
    COTTEN_MAX_DISCOVERY_PACE,
    COTTEN_MAX_DISCOVERY_SAMPLE,
    COTTEN_MAX_DISCOVERY_NETWORK_ID,
    COTTEN_MAX_DNS_PADDING,
    SOAR_RESOLVERS,
    SOAR_DISCOVERY_CANDIDATES,
    SOAR_COUNTRY,
    SOAR_DISCOVERY_WANT,
    SOAR_DISCOVERY_CONCURRENCY,
    SOAR_DISCOVERY_PACE,
    SOAR_DISCOVERY_SAMPLE,
    SOAR_SAFE_QNAME,
    SOAR_MAX_QNAME,
    SOAR_MAX_ANSWER,
    SOAR_HOLD,
    SOAR_MAX_INFLIGHT,
    SOAR_MAX_PATH_WINDOW,
    SOAR_MAX_STREAMS,
    SOAR_STREAM_WINDOW,
    SOAR_SEND_BUFFER,
    SOAR_SESSION_IDLE,
    SOAR_DIAL_TIMEOUT
}

/** What is wrong with a field; the UI maps each kind to a localized message. */
enum class DnsProblemKind {
    NAME_REQUIRED,
    DOMAIN_REQUIRED,
    DOMAIN_INVALID,
    DOMAIN_COUNT,
    KEY_REQUIRED,
    METHOD_INVALID,
    RESOLVER_INVALID,
    SINGLE_ZONE_REQUIRED,
    ZONE_INVALID,
    ZONE_TOO_LONG,
    PUBLIC_KEY_REQUIRED,
    PUBLIC_KEY_INVALID,
    DISCOVERY_OR_RESOLVER_REQUIRED,
    COUNTRY_INVALID,
    PRESET_INVALID,
    MODE_INVALID,
    OPTION_INVALID,
    NUMBER_INVALID,
    RANGE,
    TOO_LONG,
    HOLD_STEP,
    MAX_QNAME_TOO_SMALL,
    RATE_LIMIT_UNSUPPORTED,
    PADDING_NEEDS_ENCRYPTED_TRANSPORT,
    FEC_RANGE,
}

data class DnsValidationProblem(
    val field: DnsField,
    val kind: DnsProblemKind,
    val min: Int? = null,
    val max: Int? = null,
    val arg: String? = null,
)

/** Validator, domain/resolver rules and key helpers for the DNS tunnel profile forms. */
object DnsProfileValidator {

    fun validate(engine: DnsEngine, remarks: String, options: DnsProfileOptions): List<DnsValidationProblem> {
        val problems = mutableListOf<DnsValidationProblem>()
        if (remarks.isBlank()) problems += DnsValidationProblem(DnsField.NAME, DnsProblemKind.NAME_REQUIRED)
        if (engine == DnsEngine.SOAR) validateSoar(options, problems) else {
            validateCommon(options, problems)
            if (engine == DnsEngine.COTTEN) validateCotten(options, problems)
        }
        return problems
    }

    private fun validateCommon(options: DnsProfileOptions, problems: MutableList<DnsValidationProblem>) {
        val domains = DnsProfileOptions.normalizeDomains(options.domains)
        if (domains.isEmpty()) {
            problems += DnsValidationProblem(DnsField.DOMAINS, DnsProblemKind.DOMAIN_REQUIRED)
        } else {
            domains.firstOrNull { !isValidDomainName(it) }?.let {
                problems += DnsValidationProblem(DnsField.DOMAINS, DnsProblemKind.DOMAIN_INVALID, arg = it)
            }
        }
        if (options.encryptionKey.isBlank()) {
            problems += DnsValidationProblem(DnsField.ENCRYPTION_KEY, DnsProblemKind.KEY_REQUIRED)
        }
        if (options.encryptionMethod !in 0..5) {
            problems += DnsValidationProblem(DnsField.ENCRYPTION_METHOD, DnsProblemKind.METHOD_INVALID)
        }
        validateResolvers(options.resolvers, DnsField.RESOLVERS, problems)
    }

    private fun validateResolvers(text: String?, field: DnsField, problems: MutableList<DnsValidationProblem>) {
        DnsResolvers.parse(text).firstOrNull { !DnsResolvers.isValid(it) }?.let {
            problems += DnsValidationProblem(field, DnsProblemKind.RESOLVER_INVALID, arg = it)
        }
    }

    private fun validateCotten(options: DnsProfileOptions, problems: MutableList<DnsValidationProblem>) {
        val c = options.cotten
        val cottenMode = c.tunnelMode.trim().lowercase(Locale.ROOT)
        if (c.configPreset.trim().lowercase(Locale.ROOT) !in DnsOptionValues.configPresets) {
            problems += DnsValidationProblem(DnsField.COTTEN_PRESET, DnsProblemKind.PRESET_INVALID)
        }
        if (cottenMode != "legacy" && cottenMode != "cottenmax") {
            problems += DnsValidationProblem(DnsField.COTTEN_TUNNEL_MODE, DnsProblemKind.MODE_INVALID)
        }
        if (c.transport !in DnsOptionValues.cottenTransports) {
            problems += DnsValidationProblem(DnsField.COTTEN_TRANSPORT, DnsProblemKind.OPTION_INVALID)
        }
        if (c.ipMode !in DnsOptionValues.cottenIpModes) {
            problems += DnsValidationProblem(DnsField.COTTEN_IP_MODE, DnsProblemKind.OPTION_INVALID)
        }
        if (c.queryTypes.isNotBlank()) {
            val tokens = c.queryTypes.split(Regex("[,;\\s]+")).filter { it.isNotEmpty() }
            if (tokens.any { it.trim().uppercase(Locale.ROOT) !in DnsOptionValues.queryTypeTokens }) {
                problems += DnsValidationProblem(DnsField.COTTEN_QUERY_TYPES, DnsProblemKind.OPTION_INVALID)
            }
        }
        if (c.qnameLabelLength != 0) range(16, 63, c.qnameLabelLength, DnsField.COTTEN_QNAME_LABEL_LENGTH, problems)
        range(0, 100_000, c.queryRateLimit, DnsField.COTTEN_RATE_LIMIT, problems)
        if (c.queryRateScope !in DnsOptionValues.rateScopes) {
            problems += DnsValidationProblem(DnsField.COTTEN_RATE_SCOPE, DnsProblemKind.OPTION_INVALID)
        }
        range(1, 64, c.queryRateBurst, DnsField.COTTEN_RATE_BURST, problems)
        if (c.timingJitter < 0.0 || c.timingJitter > 1.0) {
            problems += DnsValidationProblem(DnsField.COTTEN_TIMING_JITTER, DnsProblemKind.RANGE, 0, 1)
        }
        range(1, 100, c.backgroundScanParallelism, DnsField.COTTEN_BG_PARALLELISM, problems)
        range(1, 65535, c.resolverDotPort, DnsField.COTTEN_DOT_PORT, problems)
        range(1, 65535, c.resolverDohPort, DnsField.COTTEN_DOH_PORT, problems)
        if (!c.resolverDohPath.trim().let { it.startsWith("/") && it.none(Char::isWhitespace) }) {
            problems += DnsValidationProblem(DnsField.COTTEN_DOH_PATH, DnsProblemKind.OPTION_INVALID)
        }
        if (cottenMode != "cottenmax") return

        val m = c.max
        if (c.queryRateLimit > 0) {
            problems += DnsValidationProblem(DnsField.COTTEN_RATE_LIMIT, DnsProblemKind.RATE_LIMIT_UNSUPPORTED)
        }
        val active = DnsProfileOptions.normalizeDomains(options.domains)
        val standby = DnsProfileOptions.normalizeDomains(m.standbyDomains)
        standby.firstOrNull { !isValidDomainName(it) }?.let {
            problems += DnsValidationProblem(DnsField.COTTEN_STANDBY_DOMAINS, DnsProblemKind.DOMAIN_INVALID, arg = it)
        }
        if ((active + standby).distinct().size > 8) {
            problems += DnsValidationProblem(DnsField.COTTEN_STANDBY_DOMAINS, DnsProblemKind.DOMAIN_COUNT, max = 8)
        }
        range(0, 1500, m.holdMs, DnsField.COTTEN_MAX_HOLD, problems)
        if (m.holdMs in 0..1500 && m.holdMs % 100 != 0) {
            problems += DnsValidationProblem(DnsField.COTTEN_MAX_HOLD, DnsProblemKind.HOLD_STEP)
        }
        if (m.fecDownloadEnabled) {
            if (m.fecDataShards !in 2..16) {
                problems += DnsValidationProblem(DnsField.COTTEN_MAX_FEC_DATA, DnsProblemKind.FEC_RANGE, 2, 16)
            }
            if (m.fecParityShards !in 1..4) {
                problems += DnsValidationProblem(DnsField.COTTEN_MAX_FEC_PARITY, DnsProblemKind.FEC_RANGE, 1, 4)
            }
        }
        range(100, 60_000, m.failoverAfterMs, DnsField.COTTEN_MAX_FAILOVER, problems)
        range(64, 253, m.safeQName, DnsField.COTTEN_MAX_SAFE_QNAME, problems)
        range(64, 253, m.maxQName, DnsField.COTTEN_MAX_QNAME, problems)
        if (m.safeQName in 64..253 && m.maxQName in 64..253 && m.maxQName < m.safeQName) {
            problems += DnsValidationProblem(DnsField.COTTEN_MAX_QNAME, DnsProblemKind.MAX_QNAME_TOO_SMALL)
        }
        range(512, 1232, m.maxAnswer, DnsField.COTTEN_MAX_ANSWER, problems)
        range(1, 1024, m.maxPathWindow, DnsField.COTTEN_MAX_PATH_WINDOW, problems)
        range(1, 4096, m.maxInflight, DnsField.COTTEN_MAX_INFLIGHT, problems)
        range(1000, 90_000, m.sessionIdleMs, DnsField.COTTEN_MAX_SESSION_IDLE, problems)
        if (m.discoveryCountry.isNotBlank() && !m.discoveryCountry.trim().matches(Regex("[A-Za-z]{2}"))) {
            problems += DnsValidationProblem(DnsField.COTTEN_MAX_DISCOVERY_COUNTRY, DnsProblemKind.COUNTRY_INVALID)
        }
        validateResolvers(m.discoveryCandidates, DnsField.COTTEN_MAX_DISCOVERY_CANDIDATES, problems)
        range(1, 4096, m.discoveryWant, DnsField.COTTEN_MAX_DISCOVERY_WANT, problems)
        range(1, 64, m.discoveryConcurrency, DnsField.COTTEN_MAX_DISCOVERY_CONCURRENCY, problems)
        range(1, 60_000, m.discoveryPaceMs, DnsField.COTTEN_MAX_DISCOVERY_PACE, problems)
        range(0, 4096, m.discoverySampleRanges, DnsField.COTTEN_MAX_DISCOVERY_SAMPLE, problems)
        if (m.discoveryNetworkId.length > 256) {
            problems += DnsValidationProblem(DnsField.COTTEN_MAX_DISCOVERY_NETWORK_ID, DnsProblemKind.TOO_LONG, max = 256)
        }
        if (m.dnsPaddingBlockSize != 0) {
            if (m.dnsPaddingBlockSize !in 16..4096) {
                problems += DnsValidationProblem(DnsField.COTTEN_MAX_DNS_PADDING, DnsProblemKind.RANGE, 16, 4096)
            }
            if (c.transport !in DnsOptionValues.encryptedTransports) {
                problems += DnsValidationProblem(
                    DnsField.COTTEN_MAX_DNS_PADDING,
                    DnsProblemKind.PADDING_NEEDS_ENCRYPTED_TRANSPORT,
                )
            }
        }
    }

    private fun validateSoar(options: DnsProfileOptions, problems: MutableList<DnsValidationProblem>) {
        val s = options.soar
        val zones = DnsProfileOptions.normalizeDomains(options.domains)
        val zone = when (zones.size) {
            0 -> {
                problems += DnsValidationProblem(DnsField.ZONE, DnsProblemKind.DOMAIN_REQUIRED)
                null
            }
            1 -> zones[0]
            else -> {
                problems += DnsValidationProblem(DnsField.ZONE, DnsProblemKind.SINGLE_ZONE_REQUIRED)
                null
            }
        }
        val safeInRange = s.safeQName in 101..253
        if (s.safeQName !in 101..253) {
            problems += DnsValidationProblem(DnsField.SOAR_SAFE_QNAME, DnsProblemKind.RANGE, 101, 253)
        }
        if (zone != null) {
            if (!isValidSoarZone(zone)) {
                problems += DnsValidationProblem(DnsField.ZONE, DnsProblemKind.ZONE_INVALID, arg = zone)
            } else if (safeInRange && soarMaxPayload(zone, s.safeQName) < 2 + 32) {
                problems += DnsValidationProblem(DnsField.ZONE, DnsProblemKind.ZONE_TOO_LONG)
            }
        }
        if (options.encryptionKey.isBlank()) {
            problems += DnsValidationProblem(DnsField.PUBLIC_KEY, DnsProblemKind.PUBLIC_KEY_REQUIRED)
        } else if (DnsPublicKey.normalize(options.encryptionKey) == null) {
            problems += DnsValidationProblem(DnsField.PUBLIC_KEY, DnsProblemKind.PUBLIC_KEY_INVALID)
        }
        if (s.transport !in DnsOptionValues.soarTransports) {
            problems += DnsValidationProblem(DnsField.SOAR_TRANSPORT, DnsProblemKind.OPTION_INVALID)
        }
        if (s.country.isNotBlank() && !s.country.trim().matches(Regex("[A-Za-z]{2}"))) {
            problems += DnsValidationProblem(DnsField.SOAR_COUNTRY, DnsProblemKind.COUNTRY_INVALID)
        }
        range(1, 32, s.discoveryWant, DnsField.SOAR_DISCOVERY_WANT, problems)
        range(1, 16, s.discoveryConcurrency, DnsField.SOAR_DISCOVERY_CONCURRENCY, problems)
        range(100, 5000, s.discoveryPaceMs, DnsField.SOAR_DISCOVERY_PACE, problems)
        range(0, 4096, s.discoverySampleRanges, DnsField.SOAR_DISCOVERY_SAMPLE, problems)
        validateResolvers(s.discoveryCandidates, DnsField.SOAR_DISCOVERY_CANDIDATES, problems)
        validateResolvers(s.resolvers, DnsField.SOAR_RESOLVERS, problems)
        if (!s.discovery && DnsResolvers.parse(s.resolvers).isEmpty()) {
            problems += DnsValidationProblem(DnsField.SOAR_RESOLVERS, DnsProblemKind.DISCOVERY_OR_RESOLVER_REQUIRED)
        }
        range(101, 253, s.maxQName, DnsField.SOAR_MAX_QNAME, problems)
        if (safeInRange && s.maxQName in 101..253 && s.maxQName < s.safeQName) {
            problems += DnsValidationProblem(DnsField.SOAR_MAX_QNAME, DnsProblemKind.MAX_QNAME_TOO_SMALL)
        }
        range(512, 1232, s.maxAnswer, DnsField.SOAR_MAX_ANSWER, problems)
        range(100, 1500, s.holdMs, DnsField.SOAR_HOLD, problems)
        range(8, 1024, s.maxInflight, DnsField.SOAR_MAX_INFLIGHT, problems)
        range(2, 128, s.maxPathWindow, DnsField.SOAR_MAX_PATH_WINDOW, problems)
        range(8, 256, s.maxStreams, DnsField.SOAR_MAX_STREAMS, problems)
        range(64, 1024, s.streamWindowKiB, DnsField.SOAR_STREAM_WINDOW, problems)
        range(32, 1024, s.sendBufferKiB, DnsField.SOAR_SEND_BUFFER, problems)
        range(15, 110, s.sessionIdleSeconds, DnsField.SOAR_SESSION_IDLE, problems)
        range(5, 120, s.dialTimeoutSeconds, DnsField.SOAR_DIAL_TIMEOUT, problems)
    }

    private fun range(min: Int, max: Int, value: Int, field: DnsField, problems: MutableList<DnsValidationProblem>) {
        if (value < min || value > max) {
            problems += DnsValidationProblem(field, DnsProblemKind.RANGE, min, max)
        }
    }

    fun isValidDomainName(name: String): Boolean {
        if (name.isEmpty() || name.length > 253) return false
        return name.split('.').all { label ->
            label.isNotEmpty() && label.length <= 63 &&
                label.all { it in 'a'..'z' || it in '0'..'9' || it == '-' || it == '_' } &&
                !label.startsWith('-') && !label.endsWith('-')
        }
    }

    /** Soar's zone rules plus the domain form used by tunnel zones (at least one dot). */
    fun isValidSoarZone(zone: String): Boolean {
        val name = zone.trim().trimEnd('.').lowercase(Locale.ROOT)
        if (name.length !in 3..253 || '.' !in name || !name.matches(Regex("[a-z0-9.-]+"))) return false
        return name.split('.').all { it.isNotEmpty() && it.length <= 63 && !it.startsWith('-') && !it.endsWith('-') }
    }

    /** Bytes available for a Soar handshake query name under [zone] at [safeQName] (upstream zone.maxPayload). */
    fun soarMaxPayload(zone: String, safeQName: Int): Int {
        val avail = minOf(safeQName, 253) - zone.length - 1
        if (avail <= 0) return 0
        var chars = avail
        while (chars > 0 && chars + (chars - 1) / 63 > avail) chars--
        return chars * 5 / 8
    }
}

/** Ed25519 public key parsing for Soar (standard base64, 32 bytes). */
object DnsPublicKey {
    fun normalize(text: String): String? {
        val raw = text.trim()
        if (raw.isEmpty()) return null
        val padded = raw + "=".repeat((4 - raw.length % 4) % 4)
        return try {
            val bytes = Base64.getDecoder().decode(padded)
            if (bytes.size == 32) Base64.getEncoder().encodeToString(bytes) else null
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}

/** Parsing and validation of resolver entries accepted by the bundled engines. */
object DnsResolvers {
    fun parse(text: String?): List<String> =
        text.orEmpty().split(Regex("[,;\\s]+")).map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    fun isValid(entry: String): Boolean {
        val text = entry.trim()
        if (text.isEmpty() || text.any(Char::isWhitespace)) return false
        if (text.startsWith('[')) {
            val close = text.indexOf(']')
            if (close <= 1) return false
            if (!AetherCoreManager.isIpv6Literal(text.substring(1, close))) return false
            val rest = text.substring(close + 1)
            if (rest.isEmpty()) return true
            return rest.startsWith(':') && isValidPort(rest.substring(1))
        }
        val slash = text.indexOf('/')
        if (slash >= 0) {
            val address = text.substring(0, slash)
            val rest = text.substring(slash + 1)
            if (!AetherCoreManager.isIpv4Literal(address)) return false
            val prefixText = rest.substringBefore(':')
            val portText = rest.substringAfter(':', "")
            val prefix = prefixText.toIntOrNull() ?: return false
            if (prefix !in 16..32) return false
            if (rest.count { it == ':' } > 1) return false
            return ':' !in rest || isValidPort(portText)
        }
        return when (text.count { it == ':' }) {
            0 -> AetherCoreManager.isIpv4Literal(text)
            1 -> AetherCoreManager.isIpv4Literal(text.substringBefore(':')) && isValidPort(text.substringAfter(':'))
            else -> AetherCoreManager.isIpv6Literal(text)
        }
    }

    private fun isValidPort(text: String): Boolean {
        if (text.isEmpty() || !text.all { it in '0'..'9' }) return false
        val port = text.toIntOrNull() ?: return false
        return port in 1..65535
    }
}

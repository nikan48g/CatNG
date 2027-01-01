package com.v2ray.ang.ui.mobile.server

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.v2ray.ang.R
import com.v2ray.ang.core.DnsField
import com.v2ray.ang.core.DnsProfileValidator
import com.v2ray.ang.core.DnsValidationProblem
import com.v2ray.ang.core.ResolverList
import com.v2ray.ang.core.ResolverListStore
import com.v2ray.ang.core.displayName
import com.v2ray.ang.dto.DnsOptionValues
import com.v2ray.ang.dto.DnsProfileOptions
import com.v2ray.ang.enums.DnsEngine
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.extension.toast
import com.v2ray.ang.ui.mobile.ResolverEditActivity
import com.v2ray.ang.ui.mobile.compose.FormDropdownField
import com.v2ray.ang.ui.mobile.compose.FormTextField
import com.v2ray.ang.ui.mobile.compose.SettingsSwitchItem

/**
 * CatNG: editor of the four DNS tunnel engines (MasterDNS, StormDNS, CottenDNS, Soar). Required
 * fields are marked with `*`, engine rules are validated before saving, and the profile is stored
 * as an ordinary profile that connects through its engine process just like every other type.
 */
class ServerDnsActivity : BaseServerActivity() {

    override val serverConfigType: EConfigType by lazy {
        EConfigType.fromInt(intent.getIntExtra("createConfigType", EConfigType.STORMDNS.value))
            ?.takeIf { DnsEngine.fromConfigType(it) != null } ?: EConfigType.STORMDNS
    }

    private val engine: DnsEngine get() = requireNotNull(DnsEngine.fromConfigType(serverConfigType))

    @Composable
    override fun EditorContent() {
        val context = LocalContext.current
        val engine = engine
        var state by rememberSaveable(stateSaver = DnsEditorState.Saver) {
            mutableStateOf(DnsEditorState.fromProfile(initialConfig))
        }
        var errors by remember { mutableStateOf(emptyList<DnsValidationProblem>()) }
        var resolverLists by remember { mutableStateOf(ResolverListStore.all()) }
        val lifecycleOwner = LocalLifecycleOwner.current

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) resolverLists = ResolverListStore.all()
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        fun update(next: DnsEditorState) {
            state = next
            if (errors.isNotEmpty()) errors = emptyList()
        }

        val resolverEditorLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                val id = result.data?.getStringExtra(ResolverEditActivity.EXTRA_RESULT_ID)
                if (!id.isNullOrBlank()) {
                    resolverLists = ResolverListStore.all()
                    update(state.copy(resolverListId = id, resolvers = "", soarResolvers = ""))
                }
            }
        }

        fun pickResolverList(list: ResolverList?) {
            update(
                if (list == null) state.copy(resolverListId = "")
                else state.copy(resolverListId = list.id, resolvers = "", soarResolvers = "")
            )
        }

        fun newResolverList() {
            resolverEditorLauncher.launch(Intent(context, ResolverEditActivity::class.java))
        }

        fun errorOf(field: DnsField): String? = errors.firstOrNull { it.field == field }?.message(context)

        fun strings(vararg labels: Int): List<String> = labels.map { context.getString(it) }

        val methodLabels = strings(
            R.string.dns_method_none,
            R.string.dns_method_xor,
            R.string.dns_method_chacha,
            R.string.dns_method_aes128,
            R.string.dns_method_aes192,
            R.string.dns_method_aes256,
        )
        val presetLabels = strings(
            R.string.dns_preset_default, R.string.dns_preset_speed, R.string.dns_preset_survival, R.string.dns_preset_tcp_survival,
        )
        val modeLabels = strings(R.string.dns_mode_legacy, R.string.dns_mode_cottenmax)
        val transportLabels = strings(
            R.string.dns_transport_preset, R.string.dns_transport_auto, R.string.dns_transport_udp, R.string.dns_transport_tcp,
            R.string.dns_transport_dot, R.string.dns_transport_doh, R.string.dns_transport_doh3, R.string.dns_transport_doq,
        )
        val ipLabels = strings(R.string.dns_ip_auto, R.string.dns_ip_dual, R.string.dns_ip_ipv4, R.string.dns_ip_ipv6)
        val queryTypeLabels = strings(
            R.string.dns_querytypes_preset, R.string.dns_querytypes_txt, R.string.dns_querytypes_txt_https,
            R.string.dns_querytypes_all,
        )
        val scopeLabels = strings(R.string.dns_scope_total, R.string.dns_scope_resolver, R.string.dns_scope_domain)
        val timingLabels = strings(R.string.dns_jitter_off, R.string.dns_jitter_light, R.string.dns_jitter_strong)
        val soarTcpLabels = strings(R.string.dns_soar_tcp_auto, R.string.dns_soar_tcp_on, R.string.dns_soar_tcp_only, R.string.dns_soar_tcp_off)

        ServerEditorScaffold(
            title = engine.title,
            onSaveClick = {
                val problems = mutableListOf<DnsValidationProblem>()
                val options = state.toOptions(engine, problems)
                if (problems.isEmpty()) problems += DnsProfileValidator.validate(engine, state.remarks, options.withResolvedResolverList())
                errors = problems
                val first = problems.firstOrNull()
                if (first != null) {
                    context.toast(first.message(context))
                } else if (!isFinishing) {
                    saveDnsProfile(state, options)
                }
            }
        ) {
            SectionTitle(R.string.dns_section_basic)
            DnsText(
                labelRes = R.string.dns_lab_name,
                value = state.remarks,
                onChange = { update(state.copy(remarks = it)) },
                required = true,
                error = errorOf(DnsField.NAME),
            )
            if (engine == DnsEngine.SOAR) {
                DnsText(
                    labelRes = R.string.dns_lab_zone,
                    value = state.domains,
                    onChange = { update(state.copy(domains = it)) },
                    required = true,
                    hint = context.getString(R.string.dns_hint_zone),
                    error = errorOf(DnsField.ZONE),
                )
                DnsText(
                    labelRes = R.string.dns_lab_public_key,
                    value = state.encryptionKey,
                    onChange = { update(state.copy(encryptionKey = it)) },
                    required = true,
                    hint = context.getString(R.string.dns_hint_public_key),
                    error = errorOf(DnsField.PUBLIC_KEY),
                )
            } else {
                DnsText(
                    labelRes = R.string.dns_lab_domains,
                    value = state.domains,
                    onChange = { update(state.copy(domains = it)) },
                    required = true,
                    hint = context.getString(R.string.dns_hint_domains),
                    error = errorOf(DnsField.DOMAINS),
                )
                DnsText(
                    labelRes = R.string.dns_lab_key,
                    value = state.encryptionKey,
                    onChange = { update(state.copy(encryptionKey = it)) },
                    required = true,
                    hint = context.getString(R.string.dns_hint_key),
                    error = errorOf(DnsField.ENCRYPTION_KEY),
                )
                DnsDropdown(
                    labelRes = R.string.dns_lab_method,
                    value = state.encryptionMethod.toString(),
                    options = DnsOptionValues.encryptionMethods.map { it.toString() }.zip(methodLabels),
                    onSelected = { update(state.copy(encryptionMethod = it.toIntOrNull() ?: 1)) },
                    error = errorOf(DnsField.ENCRYPTION_METHOD),
                )
            }

            if (engine != DnsEngine.SOAR) {
                SectionTitle(R.string.dns_section_resolvers)
                ResolverListPicker(
                    resolverListId = state.resolverListId,
                    lists = resolverLists,
                    onCustom = { pickResolverList(null) },
                    onList = { pickResolverList(it) },
                    onNew = { newResolverList() },
                )
                if (state.resolverListId.isBlank()) {
                    DnsText(
                        labelRes = R.string.dns_lab_resolvers,
                        value = state.resolvers,
                        onChange = { update(state.copy(resolvers = it)) },
                        hint = context.getString(R.string.dns_hint_resolvers),
                        error = errorOf(DnsField.RESOLVERS),
                        keyboardType = KeyboardType.Uri,
                        maxLines = 4,
                    )
                }
            }

            when (engine) {
                DnsEngine.COTTEN -> {
                    SectionTitle(R.string.dns_section_tunnel)
                    DnsDropdown(
                        labelRes = R.string.dns_lab_preset,
                        value = state.configPreset,
                        options = DnsOptionValues.configPresets.zip(presetLabels),
                        onSelected = { update(state.copy(configPreset = it)) },
                        error = errorOf(DnsField.COTTEN_PRESET),
                    )
                    DnsDropdown(
                        labelRes = R.string.dns_lab_tunnel_mode,
                        value = state.tunnelMode,
                        options = DnsOptionValues.tunnelModes.zip(modeLabels),
                        onSelected = { update(state.copy(tunnelMode = it)) },
                        error = errorOf(DnsField.COTTEN_TUNNEL_MODE),
                    )

                    SectionTitle(R.string.dns_section_resolvers)
                    DnsDropdown(
                        labelRes = R.string.dns_lab_ip_mode,
                        value = state.ipMode,
                        options = DnsOptionValues.cottenIpModes.zip(ipLabels),
                        onSelected = { update(state.copy(ipMode = it)) },
                        error = errorOf(DnsField.COTTEN_IP_MODE),
                    )
                    DnsDropdown(
                        labelRes = R.string.dns_lab_transport,
                        value = state.transport,
                        options = DnsOptionValues.cottenTransports.zip(transportLabels),
                        onSelected = { update(state.copy(transport = it)) },
                        error = errorOf(DnsField.COTTEN_TRANSPORT),
                    )
                    DnsDropdown(
                        labelRes = R.string.dns_lab_query_types,
                        value = state.queryTypes,
                        options = DnsOptionValues.queryTypeChoices.zip(queryTypeLabels),
                        onSelected = { update(state.copy(queryTypes = it)) },
                        error = errorOf(DnsField.COTTEN_QUERY_TYPES),
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_qname_label_length,
                        value = state.qnameLabelLength,
                        onChange = { update(state.copy(qnameLabelLength = it)) },
                        hint = context.getString(R.string.dns_hint_qname),
                        error = errorOf(DnsField.COTTEN_QNAME_LABEL_LENGTH),
                        keyboardType = KeyboardType.Number,
                    )
                    SettingsSwitchItem(
                        title = context.getString(R.string.dns_lab_adaptive_rate_limit),
                        checked = state.rateLimitEnabled,
                        onCheckedChange = { update(state.copy(rateLimitEnabled = it)) },
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_rate_limit,
                        value = state.queryRateLimit,
                        onChange = { update(state.copy(queryRateLimit = it)) },
                        hint = context.getString(R.string.dns_hint_rate_limit),
                        error = errorOf(DnsField.COTTEN_RATE_LIMIT),
                        keyboardType = KeyboardType.Number,
                    )
                    DnsDropdown(
                        labelRes = R.string.dns_lab_rate_scope,
                        value = state.queryRateScope,
                        options = DnsOptionValues.rateScopes.zip(scopeLabels),
                        onSelected = { update(state.copy(queryRateScope = it)) },
                        supportingText = context.getString(R.string.dns_hint_rate_scope),
                        error = errorOf(DnsField.COTTEN_RATE_SCOPE),
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_rate_burst,
                        value = state.queryRateBurst,
                        onChange = { update(state.copy(queryRateBurst = it)) },
                        error = errorOf(DnsField.COTTEN_RATE_BURST),
                        keyboardType = KeyboardType.Number,
                    )
                    DnsDropdown(
                        labelRes = R.string.dns_lab_timing_mask,
                        value = state.timingMask,
                        options = listOf("off", "light", "strong").zip(timingLabels),
                        onSelected = { update(state.copy(timingMask = it)) },
                        supportingText = context.getString(R.string.dns_hint_jitter),
                        error = errorOf(DnsField.COTTEN_TIMING_JITTER),
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_bg_parallelism,
                        value = state.backgroundScanParallelism,
                        onChange = { update(state.copy(backgroundScanParallelism = it)) },
                        error = errorOf(DnsField.COTTEN_BG_PARALLELISM),
                        keyboardType = KeyboardType.Number,
                    )

                    if (state.transport in DnsOptionValues.encryptedTransports) {
                        SectionTitle(R.string.dns_section_tls)
                        DnsText(
                            labelRes = R.string.dns_lab_tls_server_name,
                            value = state.resolverTlsServerName,
                            onChange = { update(state.copy(resolverTlsServerName = it)) },
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_tls_pin,
                            value = state.resolverTlsPin,
                            onChange = { update(state.copy(resolverTlsPin = it)) },
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_dot_port,
                            value = state.resolverDotPort,
                            onChange = { update(state.copy(resolverDotPort = it)) },
                            keyboardType = KeyboardType.Number,
                            error = errorOf(DnsField.COTTEN_DOT_PORT),
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_doh_port,
                            value = state.resolverDohPort,
                            onChange = { update(state.copy(resolverDohPort = it)) },
                            keyboardType = KeyboardType.Number,
                            error = errorOf(DnsField.COTTEN_DOH_PORT),
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_doh_path,
                            value = state.resolverDohPath,
                            onChange = { update(state.copy(resolverDohPath = it)) },
                            error = errorOf(DnsField.COTTEN_DOH_PATH),
                        )
                    }

                    if (state.tunnelMode == "cottenmax") {
                        SectionTitle(R.string.dns_section_cottenmax)
                        DnsText(
                            labelRes = R.string.dns_lab_standby_domains,
                            value = state.standbyDomains,
                            onChange = { update(state.copy(standbyDomains = it)) },
                            hint = context.getString(R.string.dns_hint_standby_domains),
                            error = errorOf(DnsField.COTTEN_STANDBY_DOMAINS),
                            maxLines = 2,
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_hold_ms,
                            value = state.holdMs,
                            onChange = { update(state.copy(holdMs = it)) },
                            hint = context.getString(R.string.dns_hint_hold),
                            error = errorOf(DnsField.COTTEN_MAX_HOLD),
                            keyboardType = KeyboardType.Number,
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_failover_ms,
                            value = state.failoverAfterMs,
                            onChange = { update(state.copy(failoverAfterMs = it)) },
                            error = errorOf(DnsField.COTTEN_MAX_FAILOVER),
                            keyboardType = KeyboardType.Number,
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_safe_qname,
                            value = state.safeQName,
                            onChange = { update(state.copy(safeQName = it)) },
                            error = errorOf(DnsField.COTTEN_MAX_SAFE_QNAME),
                            keyboardType = KeyboardType.Number,
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_max_qname,
                            value = state.maxQName,
                            onChange = { update(state.copy(maxQName = it)) },
                            error = errorOf(DnsField.COTTEN_MAX_QNAME),
                            keyboardType = KeyboardType.Number,
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_max_answer,
                            value = state.maxAnswer,
                            onChange = { update(state.copy(maxAnswer = it)) },
                            error = errorOf(DnsField.COTTEN_MAX_ANSWER),
                            keyboardType = KeyboardType.Number,
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_max_path_window,
                            value = state.maxPathWindow,
                            onChange = { update(state.copy(maxPathWindow = it)) },
                            error = errorOf(DnsField.COTTEN_MAX_PATH_WINDOW),
                            keyboardType = KeyboardType.Number,
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_max_inflight,
                            value = state.maxInflight,
                            onChange = { update(state.copy(maxInflight = it)) },
                            error = errorOf(DnsField.COTTEN_MAX_INFLIGHT),
                            keyboardType = KeyboardType.Number,
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_session_idle_ms,
                            value = state.sessionIdleMs,
                            onChange = { update(state.copy(sessionIdleMs = it)) },
                            error = errorOf(DnsField.COTTEN_MAX_SESSION_IDLE),
                            keyboardType = KeyboardType.Number,
                        )
                        SettingsSwitchItem(
                            title = context.getString(R.string.dns_lab_fec_enabled),
                            checked = state.fecDownloadEnabled,
                            onCheckedChange = { update(state.copy(fecDownloadEnabled = it)) },
                        )
                        if (state.fecDownloadEnabled) {
                            DnsText(
                                labelRes = R.string.dns_lab_fec_data,
                                value = state.fecDataShards,
                                onChange = { update(state.copy(fecDataShards = it)) },
                                error = errorOf(DnsField.COTTEN_MAX_FEC_DATA),
                                keyboardType = KeyboardType.Number,
                            )
                            DnsText(
                                labelRes = R.string.dns_lab_fec_parity,
                                value = state.fecParityShards,
                                onChange = { update(state.copy(fecParityShards = it)) },
                                error = errorOf(DnsField.COTTEN_MAX_FEC_PARITY),
                                keyboardType = KeyboardType.Number,
                            )
                        }
                        SettingsSwitchItem(
                            title = context.getString(R.string.dns_lab_qname_loss_guard),
                            checked = state.qnameLossGuard,
                            onCheckedChange = { update(state.copy(qnameLossGuard = it)) },
                        )
                        SettingsSwitchItem(
                            title = context.getString(R.string.dns_lab_label_count_jitter),
                            checked = state.labelCountJitter,
                            onCheckedChange = { update(state.copy(labelCountJitter = it)) },
                        )
                        SettingsSwitchItem(
                            title = context.getString(R.string.dns_lab_http3_fallback),
                            checked = state.http3Fallback,
                            onCheckedChange = { update(state.copy(http3Fallback = it)) },
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_dns_padding,
                            value = state.dnsPaddingBlockSize,
                            onChange = { update(state.copy(dnsPaddingBlockSize = it)) },
                            hint = context.getString(R.string.dns_hint_padding),
                            error = errorOf(DnsField.COTTEN_MAX_DNS_PADDING),
                            keyboardType = KeyboardType.Number,
                        )

                        SectionTitle(R.string.dns_section_discovery)
                        SettingsSwitchItem(
                            title = context.getString(R.string.dns_lab_discovery_enabled),
                            checked = state.discoveryEnabled,
                            onCheckedChange = { update(state.copy(discoveryEnabled = it)) },
                        )
                        if (state.discoveryEnabled) {
                            SettingsSwitchItem(
                                title = context.getString(R.string.dns_lab_discovery_cache),
                                checked = state.discoveryCacheEnabled,
                                onCheckedChange = { update(state.copy(discoveryCacheEnabled = it)) },
                            )
                            DnsText(
                                labelRes = R.string.dns_lab_discovery_country,
                                value = state.discoveryCountry,
                                onChange = { update(state.copy(discoveryCountry = it)) },
                                hint = context.getString(R.string.dns_hint_discovery_country),
                                error = errorOf(DnsField.COTTEN_MAX_DISCOVERY_COUNTRY),
                            )
                            DnsText(
                                labelRes = R.string.dns_lab_discovery_candidates,
                                value = state.discoveryCandidates,
                                onChange = { update(state.copy(discoveryCandidates = it)) },
                                hint = context.getString(R.string.dns_hint_discovery_candidates),
                                error = errorOf(DnsField.COTTEN_MAX_DISCOVERY_CANDIDATES),
                                maxLines = 2,
                            )
                            DnsText(
                                labelRes = R.string.dns_lab_discovery_want,
                                value = state.discoveryWant,
                                onChange = { update(state.copy(discoveryWant = it)) },
                                error = errorOf(DnsField.COTTEN_MAX_DISCOVERY_WANT),
                                keyboardType = KeyboardType.Number,
                            )
                            DnsText(
                                labelRes = R.string.dns_lab_discovery_concurrency,
                                value = state.discoveryConcurrency,
                                onChange = { update(state.copy(discoveryConcurrency = it)) },
                                error = errorOf(DnsField.COTTEN_MAX_DISCOVERY_CONCURRENCY),
                                keyboardType = KeyboardType.Number,
                            )
                            DnsText(
                                labelRes = R.string.dns_lab_discovery_pace,
                                value = state.discoveryPaceMs,
                                onChange = { update(state.copy(discoveryPaceMs = it)) },
                                error = errorOf(DnsField.COTTEN_MAX_DISCOVERY_PACE),
                                keyboardType = KeyboardType.Number,
                            )
                            DnsText(
                                labelRes = R.string.dns_lab_discovery_sample,
                                value = state.discoverySampleRanges,
                                onChange = { update(state.copy(discoverySampleRanges = it)) },
                                error = errorOf(DnsField.COTTEN_MAX_DISCOVERY_SAMPLE),
                                keyboardType = KeyboardType.Number,
                            )
                            DnsText(
                                labelRes = R.string.dns_lab_discovery_network_id,
                                value = state.discoveryNetworkId,
                                onChange = { update(state.copy(discoveryNetworkId = it)) },
                                error = errorOf(DnsField.COTTEN_MAX_DISCOVERY_NETWORK_ID),
                            )
                        }
                    }
                }

                DnsEngine.SOAR -> {
                    SectionTitle(R.string.dns_section_soar)
                    DnsDropdown(
                        labelRes = R.string.dns_lab_soar_transport,
                        value = state.soarTransport,
                        options = DnsOptionValues.soarTransports.zip(soarTcpLabels),
                        onSelected = { update(state.copy(soarTransport = it)) },
                        supportingText = context.getString(R.string.dns_hint_soar_transport),
                        error = errorOf(DnsField.SOAR_TRANSPORT),
                    )
                    ResolverListPicker(
                        resolverListId = state.resolverListId,
                        lists = resolverLists,
                        onCustom = { pickResolverList(null) },
                        onList = { pickResolverList(it) },
                        onNew = { newResolverList() },
                    )
                    if (state.resolverListId.isBlank()) {
                        DnsText(
                            labelRes = R.string.dns_lab_resolvers,
                            value = state.soarResolvers,
                            onChange = { update(state.copy(soarResolvers = it)) },
                            hint = context.getString(R.string.dns_hint_soar_resolvers),
                            error = errorOf(DnsField.SOAR_RESOLVERS),
                            keyboardType = KeyboardType.Uri,
                            maxLines = 3,
                        )
                    }
                    SectionTitle(R.string.dns_section_soar_discovery)
                    SettingsSwitchItem(
                        title = context.getString(R.string.dns_lab_discovery_enabled),
                        checked = state.soarDiscovery,
                        onCheckedChange = { update(state.copy(soarDiscovery = it)) },
                    )
                    if (state.soarDiscovery) {
                        SettingsSwitchItem(
                            title = context.getString(R.string.dns_lab_discovery_cache),
                            checked = state.soarDiscoveryCache,
                            onCheckedChange = { update(state.copy(soarDiscoveryCache = it)) },
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_discovery_country,
                            value = state.soarCountry,
                            onChange = { update(state.copy(soarCountry = it)) },
                            hint = context.getString(R.string.dns_hint_soar_country),
                            error = errorOf(DnsField.SOAR_COUNTRY),
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_discovery_candidates,
                            value = state.soarDiscoveryCandidates,
                            onChange = { update(state.copy(soarDiscoveryCandidates = it)) },
                            hint = context.getString(R.string.dns_hint_discovery_candidates),
                            error = errorOf(DnsField.SOAR_DISCOVERY_CANDIDATES),
                            maxLines = 2,
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_discovery_want,
                            value = state.soarDiscoveryWant,
                            onChange = { update(state.copy(soarDiscoveryWant = it)) },
                            hint = context.getString(R.string.dns_hint_soar_discovery_want),
                            error = errorOf(DnsField.SOAR_DISCOVERY_WANT),
                            keyboardType = KeyboardType.Number,
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_discovery_concurrency,
                            value = state.soarDiscoveryConcurrency,
                            onChange = { update(state.copy(soarDiscoveryConcurrency = it)) },
                            error = errorOf(DnsField.SOAR_DISCOVERY_CONCURRENCY),
                            keyboardType = KeyboardType.Number,
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_discovery_pace,
                            value = state.soarDiscoveryPaceMs,
                            onChange = { update(state.copy(soarDiscoveryPaceMs = it)) },
                            error = errorOf(DnsField.SOAR_DISCOVERY_PACE),
                            keyboardType = KeyboardType.Number,
                        )
                        DnsText(
                            labelRes = R.string.dns_lab_discovery_sample,
                            value = state.soarDiscoverySampleRanges,
                            onChange = { update(state.copy(soarDiscoverySampleRanges = it)) },
                            error = errorOf(DnsField.SOAR_DISCOVERY_SAMPLE),
                            keyboardType = KeyboardType.Number,
                        )
                    }
                    SectionTitle(R.string.dns_section_soar_tuning)
                    DnsText(
                        labelRes = R.string.dns_lab_safe_qname,
                        value = state.soarSafeQName,
                        onChange = { update(state.copy(soarSafeQName = it)) },
                        error = errorOf(DnsField.SOAR_SAFE_QNAME),
                        keyboardType = KeyboardType.Number,
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_max_qname,
                        value = state.soarMaxQName,
                        onChange = { update(state.copy(soarMaxQName = it)) },
                        error = errorOf(DnsField.SOAR_MAX_QNAME),
                        keyboardType = KeyboardType.Number,
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_max_answer,
                        value = state.soarMaxAnswer,
                        onChange = { update(state.copy(soarMaxAnswer = it)) },
                        error = errorOf(DnsField.SOAR_MAX_ANSWER),
                        keyboardType = KeyboardType.Number,
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_hold_ms,
                        value = state.soarHoldMs,
                        onChange = { update(state.copy(soarHoldMs = it)) },
                        error = errorOf(DnsField.SOAR_HOLD),
                        keyboardType = KeyboardType.Number,
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_max_inflight,
                        value = state.soarMaxInflight,
                        onChange = { update(state.copy(soarMaxInflight = it)) },
                        error = errorOf(DnsField.SOAR_MAX_INFLIGHT),
                        keyboardType = KeyboardType.Number,
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_max_path_window,
                        value = state.soarMaxPathWindow,
                        onChange = { update(state.copy(soarMaxPathWindow = it)) },
                        error = errorOf(DnsField.SOAR_MAX_PATH_WINDOW),
                        keyboardType = KeyboardType.Number,
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_soar_max_streams,
                        value = state.soarMaxStreams,
                        onChange = { update(state.copy(soarMaxStreams = it)) },
                        error = errorOf(DnsField.SOAR_MAX_STREAMS),
                        keyboardType = KeyboardType.Number,
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_soar_stream_window,
                        value = state.soarStreamWindowKiB,
                        onChange = { update(state.copy(soarStreamWindowKiB = it)) },
                        error = errorOf(DnsField.SOAR_STREAM_WINDOW),
                        keyboardType = KeyboardType.Number,
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_soar_send_buffer,
                        value = state.soarSendBufferKiB,
                        onChange = { update(state.copy(soarSendBufferKiB = it)) },
                        error = errorOf(DnsField.SOAR_SEND_BUFFER),
                        keyboardType = KeyboardType.Number,
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_soar_session_idle,
                        value = state.soarSessionIdleSeconds,
                        onChange = { update(state.copy(soarSessionIdleSeconds = it)) },
                        error = errorOf(DnsField.SOAR_SESSION_IDLE),
                        keyboardType = KeyboardType.Number,
                    )
                    DnsText(
                        labelRes = R.string.dns_lab_soar_dial_timeout,
                        value = state.soarDialTimeoutSeconds,
                        onChange = { update(state.copy(soarDialTimeoutSeconds = it)) },
                        error = errorOf(DnsField.SOAR_DIAL_TIMEOUT),
                        keyboardType = KeyboardType.Number,
                    )
                }

                else -> Unit
            }
        }
    }

    private fun saveDnsProfile(state: DnsEditorState, options: DnsProfileOptions) {
        if (isFinishing) return
        viewModel.saveServer(state.toProfile(initialConfig, engine, options))
    }
}

@Composable
private fun ResolverListPicker(
    resolverListId: String,
    lists: List<ResolverList>,
    onCustom: () -> Unit,
    onList: (ResolverList) -> Unit,
    onNew: () -> Unit,
) {
    val context = LocalContext.current
    val customLabel = stringResource(R.string.resolver_custom_option)
    val newLabel = stringResource(R.string.resolver_new_option)
    val missingLabel = stringResource(R.string.resolver_missing_option)
    val selected = lists.firstOrNull { it.id == resolverListId }
    val value = when {
        selected != null -> selected.displayName(context)
        resolverListId.isBlank() -> customLabel
        else -> missingLabel
    }
    val options = listOf(customLabel) + lists.map { it.displayName(context) } + newLabel
    FormDropdownField(
        label = stringResource(R.string.resolver_field_title),
        value = value,
        options = options,
        onValueChange = { picked ->
            when {
                picked == customLabel -> onCustom()
                picked == newLabel -> onNew()
                else -> lists.firstOrNull { it.displayName(context) == picked }?.let(onList)
            }
        },
        supportingText = when {
            selected != null -> stringResource(R.string.resolver_count, selected.count)
            resolverListId.isBlank() -> context.getString(R.string.resolver_custom_hint)
            else -> stringResource(R.string.resolver_missing_hint)
        },
    )
    if (selected != null && selected.count > 0) {
        val preview = selected.resolvers.take(3).joinToString(", ") +
            if (selected.count > 3) "  +${selected.count - 3}" else ""
        Text(
            text = preview,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        HorizontalDivider(
            modifier = Modifier.padding(top = 10.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
        Text(
            text = androidx.compose.ui.res.stringResource(title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
        )
    }
}

@Composable
private fun DnsText(
    @StringRes labelRes: Int,
    value: String,
    onChange: (String) -> Unit,
    required: Boolean = false,
    hint: String? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    maxLines: Int = 1,
) {
    val label = if (required) {
        androidx.compose.ui.res.stringResource(R.string.dns_label_required_format, androidx.compose.ui.res.stringResource(labelRes))
    } else {
        androidx.compose.ui.res.stringResource(labelRes)
    }
    FormTextField(
        label = label,
        value = value,
        onValueChange = onChange,
        keyboardType = keyboardType,
        maxLines = maxLines,
        isError = error != null,
        supportingText = error ?: hint,
    )
}

@Composable
private fun DnsDropdown(
    @StringRes labelRes: Int,
    value: String,
    options: List<Pair<String, String>>,
    onSelected: (String) -> Unit,
    supportingText: String? = null,
    error: String? = null,
) {
    val current = options.firstOrNull { it.first == value }?.second ?: value
    FormDropdownField(
        label = androidx.compose.ui.res.stringResource(labelRes),
        value = current,
        options = options.map { it.second },
        onValueChange = { picked ->
            options.firstOrNull { it.second == picked }?.let { onSelected(it.first) }
        },
        supportingText = error ?: supportingText,
    )
}

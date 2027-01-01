package com.v2ray.ang.ui.mobile.settings

import android.os.Build
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.AppConfig
import com.v2ray.ang.AppConfig.VPN
import com.v2ray.ang.R
import com.v2ray.ang.enums.Language
import com.v2ray.ang.handler.AppLocaleManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.MmkvManager.rememberMmkvBool
import com.v2ray.ang.handler.MmkvManager.rememberMmkvString
import com.v2ray.ang.root.RootManager
import com.v2ray.ang.ui.bento.Bento
import com.v2ray.ang.ui.bento.BentoBadge
import com.v2ray.ang.ui.bento.BentoCard
import com.v2ray.ang.ui.bento.BentoChip
import com.v2ray.ang.ui.bento.BentoDestination
import com.v2ray.ang.ui.bento.BentoIconButton
import com.v2ray.ang.ui.bento.BentoNav
import com.v2ray.ang.ui.bento.BentoPreferences
import com.v2ray.ang.ui.bento.BentoSectionTitle
import com.v2ray.ang.ui.bento.BentoShapes
import com.v2ray.ang.ui.bento.iconRes
import com.v2ray.ang.ui.bento.titleRes
import com.v2ray.ang.ui.mobile.compose.SettingsEditItem
import com.v2ray.ang.ui.mobile.compose.SettingsListItem
import com.v2ray.ang.ui.mobile.compose.SettingsMenuItem
import com.v2ray.ang.ui.mobile.compose.SettingsSwitchItem
import com.v2ray.ang.ui.mobile.compose.ThemeManager
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.vm.SettingsViewModel

@Composable
private fun SettingsPageFrame(content: @Composable ColumnScope.() -> Unit) {
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .verticalScrollbar(scrollState)
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun SettingsGroup(
    title: String,
    wrapInCard: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Bento.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BentoSectionTitle(
            text = title,
            modifier = Modifier.padding(start = 2.dp),
        )
        if (wrapInCard) {
            BentoCard(
                tone = c.surfaceTone,
                shape = BentoShapes.card(),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth(), content = content)
            }
        } else {
            content()
        }
    }
}

@Composable
internal fun SettingsUiPage(viewModel: SettingsViewModel) {
    var speedEnabled by rememberMmkvBool(AppConfig.PREF_SPEED_ENABLED, false)
    var confirmRemove by rememberMmkvBool(AppConfig.PREF_CONFIRM_REMOVE, false)
    var doubleColumnDisplay by rememberMmkvBool(AppConfig.PREF_DOUBLE_COLUMN_DISPLAY, false)
    var groupAllDisplay by rememberMmkvBool(AppConfig.PREF_GROUP_ALL_DISPLAY, false)
    var language by remember {
        mutableStateOf(
            MmkvManager.decodeSettingsString(AppConfig.PREF_LANGUAGE, "auto") ?: "auto"
        )
    }
    var uiModeNight by rememberMmkvString(AppConfig.PREF_UI_MODE_NIGHT, "2")
    var dynamicColor by rememberMmkvBool(AppConfig.PREF_DYNAMIC_COLOR, false)
    val palette by ThemeManager.palette.collectAsStateWithLifecycle()
    val amoled by ThemeManager.amoled.collectAsStateWithLifecycle()
    val connectStyle by remember { BentoPreferences.connectStyleFlow() }.collectAsStateWithLifecycle()
    val design by ThemeManager.design.collectAsStateWithLifecycle()
    var blockAds by remember { mutableStateOf(com.v2ray.ang.handler.SetupRouting.hasBlockAds()) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val regionCode = com.v2ray.ang.handler.SetupPreferences.regionCode()
    val darkTheme = Bento.colors.dark

    val dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    LaunchedEffect(dynamicColorSupported) {
        if (!dynamicColorSupported && dynamicColor) {
            dynamicColor = false
            ThemeManager.setDynamicColorEnabled(false)
        }
    }

    val languageEntries = Language.languageEntries
    val languageValues = Language.languageValues
    val uiModeNightEntries = stringArrayResource(R.array.ui_mode_night).toList()
    val uiModeNightValues = stringArrayResource(R.array.ui_mode_night_value).toList()

    SettingsPageFrame {
        SettingsGroup(title = stringResource(R.string.title_ui_settings)) {
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_speed_enabled),
                summary = stringResource(R.string.summary_pref_speed_enabled),
                checked = speedEnabled,
                onCheckedChange = { speedEnabled = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_confirm_remove),
                summary = stringResource(R.string.summary_pref_confirm_remove),
                checked = confirmRemove,
                onCheckedChange = { confirmRemove = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_double_column_display),
                summary = stringResource(R.string.summary_pref_double_column_display),
                checked = doubleColumnDisplay,
                onCheckedChange = {
                    doubleColumnDisplay = it
                    com.v2ray.ang.handler.SettingsChangeManager.makeSetupGroupTab()
                }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_group_all_display),
                summary = stringResource(R.string.summary_pref_group_all_display),
                checked = groupAllDisplay,
                onCheckedChange = {
                    groupAllDisplay = it
                    com.v2ray.ang.handler.SettingsChangeManager.makeSetupGroupTab()
                }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_dynamic_color),
                summary = stringResource(R.string.summary_pref_dynamic_color),
                checked = dynamicColor,
                enabled = dynamicColorSupported,
                onCheckedChange = {
                    dynamicColor = it
                    ThemeManager.setDynamicColorEnabled(it)
                }
            )
            SettingsListItem(
                title = stringResource(R.string.title_language),
                entries = languageEntries,
                values = languageValues,
                selectedValue = language,
                onSelected = {
                    language = it
                    AppLocaleManager.setApplicationLanguage(it)
                }
            )
            SettingsListItem(
                title = stringResource(R.string.design_title),
                entries = listOf(
                    stringResource(R.string.design_bento),
                    stringResource(R.string.design_pixel),
                    stringResource(R.string.design_classic),
                    stringResource(R.string.design_glass),
                    stringResource(R.string.design_noir),
                ),
                values = com.v2ray.ang.ui.bento.BentoDesigns.DESIGNS,
                selectedValue = design,
                onSelected = { ThemeManager.setDesign(it) },
            )
            SettingsListItem(
                title = stringResource(R.string.title_pref_ui_mode_night),
                entries = uiModeNightEntries,
                values = uiModeNightValues,
                selectedValue = uiModeNight,
                onSelected = {
                    uiModeNight = it
                    ThemeManager.setThemeMode(it)
                }
            )
            SettingsListItem(
                title = stringResource(R.string.connect_styles_title),
                entries = listOf(
                    stringResource(R.string.connect_style_slide),
                    stringResource(R.string.connect_style_morph),
                    stringResource(R.string.connect_style_button),
                    stringResource(R.string.connect_style_rail),
                    stringResource(R.string.connect_style_hold),
                    stringResource(R.string.connect_style_tile),
                ),
                values = BentoPreferences.CONNECT_STYLES,
                selectedValue = connectStyle,
                onSelected = { BentoPreferences.saveConnectStyle(it) },
            )
            SettingsSwitchItem(
                title = stringResource(R.string.setup_amoled_title),
                summary = stringResource(R.string.setup_amoled_sum),
                checked = amoled,
                enabled = darkTheme,
                onCheckedChange = { ThemeManager.setAmoled(it) },
            )
        }
        SettingsGroup(title = stringResource(R.string.setup_palette_title)) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(com.v2ray.ang.ui.bento.ZedBentoPalettes.IDS, key = { it }) { id ->
                    com.v2ray.ang.ui.setup.PaletteSwatch(
                        id = id,
                        dark = darkTheme,
                        seed = Color(0xFF7C5CFF),
                        selected = palette == id,
                    ) { ThemeManager.setPalette(id) }
                }
            }
        }
        SettingsGroup(title = stringResource(R.string.settings_setup_title), wrapInCard = true) {
            SettingsMenuItem(
                title = stringResource(R.string.settings_setup_replay),
                subtitle = if (regionCode.isBlank()) stringResource(R.string.settings_setup_region_none)
                else stringResource(R.string.settings_setup_region, com.v2ray.ang.handler.RegionNames.name(regionCode), regionCode),
                onClick = {
                    context.startActivity(android.content.Intent(context, com.v2ray.ang.ui.setup.SetupActivity::class.java))
                },
            )
            SettingsSwitchItem(
                title = stringResource(R.string.settings_block_ads_title),
                summary = stringResource(R.string.settings_block_ads_summary),
                checked = blockAds,
                onCheckedChange = { enabled ->
                    blockAds = enabled
                    com.v2ray.ang.handler.SetupRouting.setBlockAds(enabled)
                },
            )
        }
    }
}

@Composable
internal fun SettingsVpnPage(viewModel: SettingsViewModel) {
    var localDns by rememberMmkvBool(AppConfig.PREF_LOCAL_DNS_ENABLED, true)
    var fakeDns by rememberMmkvBool(AppConfig.PREF_FAKE_DNS_ENABLED, true)
    var appendHttpProxy by rememberMmkvBool(AppConfig.PREF_APPEND_HTTP_PROXY, false)
    var vpnDns by rememberMmkvString(AppConfig.PREF_VPN_DNS, "")
    var vpnBypassLan by rememberMmkvString(AppConfig.PREF_VPN_BYPASS_LAN, AppConfig.DEFAULT_VPN_BYPASS_LAN)
    var vpnInterfaceAddress by rememberMmkvString(AppConfig.PREF_VPN_INTERFACE_ADDRESS_CONFIG_INDEX, "0")
    var vpnMtu by rememberMmkvString(AppConfig.PREF_VPN_MTU, "")

    var hevTunLogLevel by rememberMmkvString(AppConfig.PREF_HEV_TUNNEL_LOGLEVEL, AppConfig.DEFAULT_HEV_TUNNEL_LOGLEVEL)
    var hevTunRwTimeout by rememberMmkvString(AppConfig.PREF_HEV_TUNNEL_RW_TIMEOUT, "")
    var useHevTun by rememberMmkvBool(AppConfig.PREF_USE_HEV_TUNNEL, false)

    var enableLocalProxy by rememberMmkvBool(AppConfig.PREF_ENABLE_LOCAL_PROXY, true)
    var ipv6Enabled by rememberMmkvBool(AppConfig.PREF_IPV6_ENABLED, AppConfig.DEFAULT_IPV6_ENABLED)
    var preferIpv6 by rememberMmkvBool(AppConfig.PREF_PREFER_IPV6, false)

    // These live on the Mode page; read from storage so VPN controls that depend on them match the
    // saved mode even when this page is opened on its own.
    @Suppress("NAME_SHADOWING")
    val mode by rememberMmkvString(AppConfig.PREF_MODE, VPN)
    val enableRootMode by rememberMmkvBool(AppConfig.PREF_ROOT_MODE_ENABLE, false)
    val lanSharing by rememberMmkvBool(AppConfig.PREF_ROOT_LAN_SHARING, false)

    val isVpn = mode == VPN
    val hevTunEnabled = isVpn && useHevTun
    // the core also keeps the local proxy for the root mode and its LAN sharing, which reach it through HEV
    val localProxyForced = hevTunEnabled || enableRootMode || lanSharing
    val effectiveLocalProxy = enableLocalProxy || localProxyForced

    val bypassLanEntries = stringArrayResource(R.array.vpn_bypass_lan).toList()
    val bypassLanValues = stringArrayResource(R.array.vpn_bypass_lan_value).toList()
    val interfaceAddrEntries = stringArrayResource(R.array.vpn_interface_address).toList()
    val interfaceAddrValues = stringArrayResource(R.array.vpn_interface_address_value).toList()
    val hevLogEntries = stringArrayResource(R.array.hev_tunnel_loglevel).toList()
    val hevLogValues = stringArrayResource(R.array.hev_tunnel_loglevel).toList()

    SettingsPageFrame {
        SettingsGroup(title = stringResource(R.string.title_vpn_settings)) {
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_ipv6_enabled),
                summary = stringResource(R.string.summary_pref_ipv6_enabled),
                checked = ipv6Enabled,
                onCheckedChange = { ipv6Enabled = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_prefer_ipv6),
                summary = stringResource(R.string.summary_pref_prefer_ipv6),
                checked = preferIpv6,
                onCheckedChange = { preferIpv6 = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_local_dns_enabled),
                summary = stringResource(R.string.summary_pref_local_dns_enabled),
                checked = localDns,
                enabled = isVpn,
                onCheckedChange = { localDns = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_fake_dns_enabled),
                summary = stringResource(R.string.summary_pref_fake_dns_enabled),
                checked = fakeDns,
                enabled = isVpn && localDns,
                onCheckedChange = { fakeDns = it }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_vpn_dns),
                value = vpnDns,
                enabled = isVpn && !localDns,
                onValueChanged = { vpnDns = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_append_http_proxy),
                summary = stringResource(R.string.summary_pref_append_http_proxy),
                checked = appendHttpProxy,
                enabled = effectiveLocalProxy,
                onCheckedChange = { appendHttpProxy = it }
            )
            SettingsListItem(
                title = stringResource(R.string.title_pref_vpn_bypass_lan),
                entries = bypassLanEntries,
                values = bypassLanValues,
                selectedValue = vpnBypassLan,
                enabled = isVpn,
                onSelected = { vpnBypassLan = it }
            )
            SettingsListItem(
                title = stringResource(R.string.title_pref_vpn_interface_address),
                entries = interfaceAddrEntries,
                values = interfaceAddrValues,
                selectedValue = vpnInterfaceAddress,
                enabled = isVpn,
                onSelected = { vpnInterfaceAddress = it }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_vpn_mtu),
                value = vpnMtu,
                enabled = isVpn,
                keyboardNumber = true,
                onValueChanged = { vpnMtu = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_use_hev_tunnel),
                summary = stringResource(R.string.summary_pref_use_hev_tunnel),
                checked = useHevTun,
                enabled = isVpn,
                onCheckedChange = {
                    useHevTun = it
                    if (it && !enableLocalProxy) {
                        enableLocalProxy = true
                    }
                }
            )
            SettingsListItem(
                title = stringResource(R.string.title_pref_hev_tunnel_loglevel),
                entries = hevLogEntries,
                values = hevLogValues,
                selectedValue = hevTunLogLevel,
                enabled = hevTunEnabled,
                onSelected = { hevTunLogLevel = it }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_hev_tunnel_rw_timeout),
                value = hevTunRwTimeout,
                enabled = hevTunEnabled,
                keyboardNumber = true,
                onValueChanged = { hevTunRwTimeout = it }
            )
        }
    }
}

@Composable
internal fun SettingsCorePage(viewModel: SettingsViewModel) {
    val aetherListenPort by viewModel.aetherListenPort.collectAsStateWithLifecycle()

    var enableLocalProxy by rememberMmkvBool(AppConfig.PREF_ENABLE_LOCAL_PROXY, true)
    var socksPort by rememberMmkvString(AppConfig.PREF_SOCKS_PORT, "")
    var dynamicSocksPort by rememberMmkvBool(AppConfig.PREF_DYNAMIC_SOCKS_PORT, false)
    var socksUsername by rememberMmkvString(AppConfig.PREF_SOCKS_USERNAME, "")
    var socksPassword by rememberMmkvString(AppConfig.PREF_SOCKS_PASSWORD, "")
    var socksEnableUdp by rememberMmkvBool(AppConfig.PREF_SOCKS_ENABLE_UDP, AppConfig.DEFAULT_SOCKS_ENABLE_UDP)
    var proxySharing by rememberMmkvBool(AppConfig.PREF_PROXY_SHARING, false)
    var appendHttpProxy by rememberMmkvBool(AppConfig.PREF_APPEND_HTTP_PROXY, false)

    var ipv6Enabled by rememberMmkvBool(AppConfig.PREF_IPV6_ENABLED, AppConfig.DEFAULT_IPV6_ENABLED)
    var sniffingEnabled by rememberMmkvBool(AppConfig.PREF_SNIFFING_ENABLED, true)
    var routeOnlyEnabled by rememberMmkvBool(AppConfig.PREF_ROUTE_ONLY_ENABLED, false)
    var remoteDns by rememberMmkvString(AppConfig.PREF_REMOTE_DNS, "")
    var domesticDns by rememberMmkvString(AppConfig.PREF_DOMESTIC_DNS, "")
    var dnsParallelQuery by rememberMmkvBool(AppConfig.PREF_DNS_PARALLEL_QUERY, false)
    var dnsServeStale by rememberMmkvBool(AppConfig.PREF_DNS_SERVE_STALE, false)
    var validateRegion by rememberMmkvBool(AppConfig.PREF_DNS_VALIDATE_REGION, false)
    var dnsHosts by rememberMmkvString(AppConfig.PREF_DNS_HOSTS, "")
    var coreLogLevel by rememberMmkvString(AppConfig.PREF_LOGLEVEL, "warning")
    var outboundResolveMethod by rememberMmkvString(AppConfig.PREF_OUTBOUND_DOMAIN_RESOLVE_METHOD, AppConfig.DEFAULT_OUTBOUND_DOMAIN_RESOLVE_METHOD)
    var hysteriaPortHoppingInterval by rememberMmkvString(AppConfig.PREF_HYSTERIA_PORT_HOPPING_INTERVAL, "30")

    val mode by rememberMmkvString(AppConfig.PREF_MODE, VPN)
    val useHevTun by rememberMmkvBool(AppConfig.PREF_USE_HEV_TUNNEL, false)
    val enableRootMode by rememberMmkvBool(AppConfig.PREF_ROOT_MODE_ENABLE, false)
    val lanSharing by rememberMmkvBool(AppConfig.PREF_ROOT_LAN_SHARING, false)

    val isVpn = mode == VPN
    val hevTunEnabled = isVpn && useHevTun
    val localProxyForced = hevTunEnabled || enableRootMode || lanSharing
    val effectiveLocalProxy = enableLocalProxy || localProxyForced

    val coreLogLevelEntries = stringArrayResource(R.array.core_loglevel).toList()
    val coreLogLevelValues = stringArrayResource(R.array.core_loglevel).toList()
    val outboundResolveEntries = stringArrayResource(R.array.outbound_domain_resolve_method).toList()
    val outboundResolveValues = stringArrayResource(R.array.outbound_domain_resolve_method_value).toList()

    SettingsPageFrame {
        SettingsGroup(title = stringResource(R.string.title_core_settings)) {
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_sniffing_enabled),
                summary = stringResource(R.string.summary_pref_sniffing_enabled),
                checked = sniffingEnabled,
                onCheckedChange = { sniffingEnabled = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_route_only_enabled),
                summary = stringResource(R.string.summary_pref_route_only_enabled),
                checked = routeOnlyEnabled,
                onCheckedChange = { routeOnlyEnabled = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_enable_local_proxy),
                summary = stringResource(R.string.summary_pref_enable_local_proxy),
                checked = enableLocalProxy,
                enabled = !localProxyForced,
                onCheckedChange = {
                    if (!localProxyForced) {
                        enableLocalProxy = it
                        if (!it && appendHttpProxy) {
                            appendHttpProxy = false
                        }
                    }
                }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_proxy_sharing_enabled),
                summary = stringResource(R.string.summary_pref_proxy_sharing_enabled),
                checked = proxySharing,
                enabled = effectiveLocalProxy,
                onCheckedChange = { proxySharing = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_dynamic_socks_port),
                summary = stringResource(R.string.summary_pref_dynamic_socks_port),
                checked = dynamicSocksPort,
                enabled = effectiveLocalProxy,
                onCheckedChange = { dynamicSocksPort = it }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_socks_port),
                value = socksPort,
                enabled = effectiveLocalProxy && !dynamicSocksPort,
                keyboardNumber = true,
                onValueChanged = { socksPort = it }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_socks_username),
                value = socksUsername,
                enabled = effectiveLocalProxy,
                onValueChanged = { socksUsername = it }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_socks_password),
                value = socksPassword,
                enabled = effectiveLocalProxy,
                isPassword = true,
                onValueChanged = { socksPassword = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_socks_enable_udp),
                summary = stringResource(R.string.summary_pref_socks_enable_udp),
                checked = socksEnableUdp,
                enabled = effectiveLocalProxy,
                onCheckedChange = { socksEnableUdp = it }
            )
            // PattNG: the port every Aether core listens on, the three after it taken as well; it is there with or without the local proxy.
            SettingsEditItem(
                title = stringResource(R.string.title_pref_aether_listen_port),
                value = aetherListenPort,
                keyboardNumber = true,
                onValueChanged = viewModel::setAetherListenPort
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_remote_dns),
                value = remoteDns,
                onValueChanged = { remoteDns = it }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_domestic_dns),
                value = domesticDns,
                onValueChanged = { domesticDns = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_dns_parallel_query),
                summary = stringResource(R.string.summary_dns_parallel_query),
                checked = dnsParallelQuery,
                onCheckedChange = { dnsParallelQuery = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_dns_serve_stale),
                summary = stringResource(R.string.summary_dns_serve_stale),
                checked = dnsServeStale,
                onCheckedChange = { dnsServeStale = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_dns_validate_region),
                summary = stringResource(R.string.summary_pref_dns_validate_region),
                checked = validateRegion,
                onCheckedChange = { validateRegion = it }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_dns_hosts),
                value = dnsHosts,
                onValueChanged = { dnsHosts = it }
            )
            SettingsListItem(
                title = stringResource(R.string.title_core_loglevel),
                entries = coreLogLevelEntries,
                values = coreLogLevelValues,
                selectedValue = coreLogLevel,
                onSelected = { coreLogLevel = it }
            )
            SettingsListItem(
                title = stringResource(R.string.title_outbound_domain_resolve_method),
                entries = outboundResolveEntries,
                values = outboundResolveValues,
                selectedValue = outboundResolveMethod,
                onSelected = { outboundResolveMethod = it }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_hysteria_port_hopping_interval),
                value = hysteriaPortHoppingInterval,
                onValueChanged = { hysteriaPortHoppingInterval = it }
            )
        }
    }
}

@Composable
internal fun SettingsObservatoryPage(viewModel: SettingsViewModel) {
    var observatoryLeastPingInterval by rememberMmkvString(AppConfig.PREF_OBSERVATORY_LEAST_PING_INTERVAL, AppConfig.OBSERVATORY_LEAST_PING_INTERVAL)
    var observatoryLeastLoadInterval by rememberMmkvString(AppConfig.PREF_OBSERVATORY_LEAST_LOAD_INTERVAL, AppConfig.OBSERVATORY_LEAST_LOAD_INTERVAL)
    var observatoryLeastLoadMethod by rememberMmkvString(AppConfig.PREF_OBSERVATORY_LEAST_LOAD_METHOD, AppConfig.OBSERVATORY_LEAST_LOAD_METHOD)
    var observatoryLeastLoadSampling by rememberMmkvString(AppConfig.PREF_OBSERVATORY_LEAST_LOAD_SAMPLING, AppConfig.OBSERVATORY_LEAST_LOAD_SAMPLING)
    var observatoryLeastLoadTimeout by rememberMmkvString(AppConfig.PREF_OBSERVATORY_LEAST_LOAD_TIMEOUT, AppConfig.OBSERVATORY_LEAST_LOAD_TIMEOUT)

    val observatoryLeastLoadMethodEntries = stringArrayResource(R.array.observatory_least_load_method).toList()
    val observatoryLeastLoadMethodValues = stringArrayResource(R.array.observatory_least_load_method).toList()

    SettingsPageFrame {
        SettingsGroup(title = stringResource(R.string.title_observatory_settings)) {
            SettingsEditItem(
                title = stringResource(R.string.title_pref_observatory_least_ping_interval),
                value = observatoryLeastPingInterval,
                onValueChanged = {
                    viewModel.validateObservatoryDuration(it)?.let { value ->
                        observatoryLeastPingInterval = value
                    }
                }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_observatory_least_load_interval),
                value = observatoryLeastLoadInterval,
                onValueChanged = {
                    viewModel.validateObservatoryDuration(it)?.let { value ->
                        observatoryLeastLoadInterval = value
                    }
                }
            )
            SettingsListItem(
                title = stringResource(R.string.title_pref_observatory_least_load_method),
                entries = observatoryLeastLoadMethodEntries,
                values = observatoryLeastLoadMethodValues,
                selectedValue = observatoryLeastLoadMethod,
                onSelected = { observatoryLeastLoadMethod = it }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_observatory_least_load_sampling),
                value = observatoryLeastLoadSampling,
                keyboardNumber = true,
                onValueChanged = {
                    viewModel.validateObservatorySampling(it)?.let { value ->
                        observatoryLeastLoadSampling = value
                    }
                }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_observatory_least_load_timeout),
                value = observatoryLeastLoadTimeout,
                onValueChanged = {
                    viewModel.validateObservatoryDuration(it)?.let { value ->
                        observatoryLeastLoadTimeout = value
                    }
                }
            )
        }
    }
}

@Composable
internal fun SettingsAdvancedPage(
    viewModel: SettingsViewModel,
    systemVpnSettingsAvailable: Boolean,
    onSystemVpnSettingsClicked: () -> Unit,
) {
    var isBooted by rememberMmkvBool(AppConfig.PREF_IS_BOOTED, false)
    var delayTestUrl by rememberMmkvString(AppConfig.PREF_DELAY_TEST_URL, "")
    var realPingConcurrency by rememberMmkvString(AppConfig.PREF_REAL_PING_CONCURRENCY, "16")
    var ipApiUrl by rememberMmkvString(AppConfig.PREF_IP_API_URL, "")
    var autoRemoveInvalidAfterTest by rememberMmkvBool(AppConfig.PREF_AUTO_REMOVE_INVALID_AFTER_TEST, false)
    var autoSortAfterTest by rememberMmkvBool(AppConfig.PREF_AUTO_SORT_AFTER_TEST, false)

    SettingsPageFrame {
        SettingsGroup(title = stringResource(R.string.title_advanced)) {
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_is_booted),
                summary = stringResource(R.string.summary_pref_is_booted),
                checked = isBooted,
                onCheckedChange = { isBooted = it }
            )
            if (systemVpnSettingsAvailable) {
                SettingsMenuItem(
                    title = stringResource(R.string.title_system_vpn_settings),
                    subtitle = stringResource(R.string.summary_system_vpn_settings),
                    onClick = onSystemVpnSettingsClicked
                )
            }
            SettingsEditItem(
                title = stringResource(R.string.title_pref_delay_test_url),
                value = delayTestUrl,
                onValueChanged = { delayTestUrl = it }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_real_ping_concurrency),
                value = realPingConcurrency,
                keyboardNumber = true,
                onValueChanged = { realPingConcurrency = it }
            )
            SettingsEditItem(
                title = stringResource(R.string.title_pref_ip_api_url),
                value = ipApiUrl,
                onValueChanged = { ipApiUrl = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_auto_remove_invalid_after_test),
                summary = stringResource(R.string.summary_pref_auto_remove_invalid_after_test),
                checked = autoRemoveInvalidAfterTest,
                onCheckedChange = { autoRemoveInvalidAfterTest = it }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_pref_auto_sort_after_test),
                summary = stringResource(R.string.summary_pref_auto_sort_after_test),
                checked = autoSortAfterTest,
                onCheckedChange = { autoSortAfterTest = it }
            )
        }
    }
}

@Composable
internal fun SettingsModePage(
    viewModel: SettingsViewModel,
    onModeHelpClicked: () -> Unit,
) {
    var mode by rememberMmkvString(AppConfig.PREF_MODE, VPN)
    var enableRootMode by rememberMmkvBool(AppConfig.PREF_ROOT_MODE_ENABLE, false)
    var lanSharing by rememberMmkvBool(AppConfig.PREF_ROOT_LAN_SHARING, false)

    val modeEntries = stringArrayResource(R.array.mode_entries).toList()
    val modeValues = stringArrayResource(R.array.mode_value).toList()

    SettingsPageFrame {
        SettingsGroup(title = stringResource(R.string.title_mode_settings)) {
            SettingsListItem(
                title = stringResource(R.string.title_mode),
                entries = modeEntries,
                values = modeValues,
                selectedValue = mode,
                onSelected = { mode = it }
            )
            SettingsMenuItem(
                title = stringResource(R.string.title_mode_help),
                onClick = onModeHelpClicked
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_root_mode_enabled),
                summary = stringResource(R.string.summary_root_mode_enabled),
                checked = enableRootMode,
                onCheckedChange = { newValue ->
                    if (newValue && !RootManager.cachedRoot()) {
                        viewModel.checkAndRequestRoot {
                            enableRootMode = true
                        }
                    } else {
                        enableRootMode = newValue
                    }
                }
            )
            SettingsSwitchItem(
                title = stringResource(R.string.title_root_lan_sharing),
                summary = stringResource(R.string.summary_root_lan_sharing),
                checked = lanSharing,
                onCheckedChange = { newValue ->
                    if (newValue && !RootManager.cachedRoot()) {
                        viewModel.checkAndRequestRoot {
                            lanSharing = true
                        }
                    } else {
                        lanSharing = newValue
                    }
                }
            )
        }
    }
}

@Composable
internal fun SettingsNavigationPage() {
    val c = Bento.colors
    var tabs by remember { mutableStateOf(BentoPreferences.dockTabs()) }
    val fixed = BentoNav.FIXED
    val maxOptional = (BentoNav.MAX_TABS - fixed.size).coerceAtLeast(0)
    val middle = tabs.filter { it !in fixed }
    val optional = BentoDestination.entries.filter { it !in fixed }
    val available = optional.filter { it !in middle }

    fun update(newTabs: List<BentoDestination>) {
        val normalized = BentoNav.normalize(newTabs)
        tabs = normalized
        BentoPreferences.saveDockTabs(normalized)
    }

    fun moveMiddle(from: Int, to: Int) {
        if (from !in middle.indices || to !in middle.indices) return
        val list = middle.toMutableList()
        val item = list.removeAt(from)
        list.add(to, item)
        update(list)
    }

    SettingsPageFrame {
        BentoCard(
            tone = c.surfaceTone,
            shape = BentoShapes.card(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.bento_nav_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted,
            )
        }

        SettingsGroup(title = stringResource(R.string.bento_nav_current), wrapInCard = true) {
            tabs.forEach { dest ->
                val isFixed = dest in fixed
                val middleIndex = middle.indexOf(dest)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BentoBadge(
                        iconRes = dest.iconRes(),
                        container = if (isFixed) c.stage else c.surface2,
                        content = if (isFixed) c.goodOnStage else c.muted,
                        size = 38.dp,
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(Modifier.padding(start = 12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(dest.titleRes()),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = c.ink,
                        )
                        if (isFixed) {
                            Text(
                                text = stringResource(R.string.bento_nav_fixed),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                            )
                        }
                    }
                    if (!isFixed) {
                        BentoIconButton(
                            iconRes = R.drawable.ic_expand_more_24dp,
                            label = stringResource(R.string.bento_nav_move_up),
                            onClick = { moveMiddle(middleIndex, middleIndex - 1) },
                            container = Color.Transparent,
                            content = c.muted,
                            size = 38.dp,
                            enabled = middleIndex > 0,
                            modifier = Modifier.graphicsLayer { rotationZ = 180f },
                        )
                        BentoIconButton(
                            iconRes = R.drawable.ic_expand_more_24dp,
                            label = stringResource(R.string.bento_nav_move_down),
                            onClick = { moveMiddle(middleIndex, middleIndex + 1) },
                            container = Color.Transparent,
                            content = c.muted,
                            size = 38.dp,
                            enabled = middleIndex in 0 until middle.lastIndex,
                        )
                        BentoIconButton(
                            iconRes = R.drawable.ic_delete_24dp,
                            label = stringResource(R.string.bento_nav_remove),
                            onClick = { update(tabs.filter { it != dest }) },
                            container = Color.Transparent,
                            content = c.muted,
                            size = 38.dp,
                        )
                    }
                }
            }
        }

        SettingsGroup(title = stringResource(R.string.bento_nav_available), wrapInCard = true) {
            if (middle.size >= maxOptional) {
                Text(
                    text = stringResource(R.string.bento_nav_limit),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
            } else if (available.isEmpty()) {
                Text(
                    text = stringResource(R.string.bento_nav_all_added),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
            } else {
                available.forEach { dest ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BentoBadge(
                            iconRes = dest.iconRes(),
                            container = c.surface2,
                            content = c.muted,
                            size = 38.dp,
                            shape = RoundedCornerShape(12.dp),
                        )
                        Spacer(Modifier.padding(start = 12.dp))
                        Text(
                            text = stringResource(dest.titleRes()),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = c.ink,
                            modifier = Modifier.weight(1f),
                        )
                        BentoIconButton(
                            iconRes = R.drawable.ic_add_24dp,
                            label = stringResource(R.string.bento_nav_add),
                            onClick = { update(tabs + dest) },
                            container = Color.Transparent,
                            content = c.lime,
                            size = 38.dp,
                            enabled = middle.size < maxOptional,
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            BentoChip(
                label = stringResource(R.string.bento_nav_reset),
                selected = false,
                onClick = { update(BentoNav.DEFAULT) },
            )
        }
    }
}

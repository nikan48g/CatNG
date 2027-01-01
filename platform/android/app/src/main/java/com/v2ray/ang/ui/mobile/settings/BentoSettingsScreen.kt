package com.v2ray.ang.ui.mobile.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.ui.bento.Bento
import com.v2ray.ang.ui.bento.BentoBackButton
import com.v2ray.ang.ui.bento.BentoDestination
import com.v2ray.ang.ui.bento.BentoDock
import com.v2ray.ang.ui.bento.BentoDockReservedHeight
import com.v2ray.ang.ui.bento.BentoHub
import com.v2ray.ang.ui.bento.BentoHubEntry
import com.v2ray.ang.ui.bento.BentoNavigator
import com.v2ray.ang.ui.bento.BentoPreferences
import com.v2ray.ang.ui.bento.BentoTileSize
import com.v2ray.ang.ui.bento.BentoTileSlot
import com.v2ray.ang.ui.bento.BentoToneKind
import com.v2ray.ang.ui.bento.BentoTopBar
import com.v2ray.ang.ui.bento.rememberBentoDockTabs
import com.v2ray.ang.ui.mobile.AboutActivity
import com.v2ray.ang.ui.mobile.BackupActivity
import com.v2ray.ang.ui.mobile.CheckUpdateActivity
import com.v2ray.ang.ui.mobile.LogcatActivity
import com.v2ray.ang.ui.mobile.UserAssetActivity
import com.v2ray.ang.vm.SettingsViewModel

enum class SettingsPage {
    Root,
    Ui,
    Vpn,
    Core,
    Observatory,
    Advanced,
    Mode,
    Navigation,
}

object SettingsTileDefaults {
    val entries: List<BentoTileSlot> = listOf(
        BentoTileSlot("ui", BentoTileSize.Wide),
        BentoTileSlot("vpn", BentoTileSize.Small),
        BentoTileSlot("core", BentoTileSize.Tall),
        BentoTileSlot("observatory", BentoTileSize.Small),
        BentoTileSlot("advanced", BentoTileSize.Small),
        BentoTileSlot("mode", BentoTileSize.Small),
        BentoTileSlot("subscriptions", BentoTileSize.Wide),
        BentoTileSlot("routing", BentoTileSize.Small),
        BentoTileSlot("per-app", BentoTileSize.Small),
        BentoTileSlot("resolvers", BentoTileSize.Small),
        BentoTileSlot("thefeed", BentoTileSize.Small),
        BentoTileSlot("user-assets", BentoTileSize.Small),
        BentoTileSlot("logcat", BentoTileSize.Small),
        BentoTileSlot("check-update", BentoTileSize.Small),
        BentoTileSlot("backup-restore", BentoTileSize.Small),
        BentoTileSlot("about", BentoTileSize.Small),
        BentoTileSlot("navigation", BentoTileSize.Wide),
    )

    fun keys(): List<String> = entries.map { it.key }
}

@Composable
fun BentoSettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    onModeHelpClicked: () -> Unit,
    onSystemVpnSettingsClicked: () -> Unit,
    onOpenDestination: (BentoDestination) -> Unit,
    onOpenActivity: (Class<*>) -> Unit,
) {
    val c = Bento.colors
    val context = LocalContext.current
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val systemVpnSettingsAvailable by viewModel.systemVpnSettingsAvailable.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(SettingsPage.Root) }
    var layout by remember {
        mutableStateOf(
            BentoPreferences.settingsTiles(
                available = SettingsTileDefaults.keys(),
                defaults = SettingsTileDefaults.entries,
            )
        )
    }
    val dockTabs = rememberBentoDockTabs()
    val dockReserved = BentoDockReservedHeight()

    BackHandler {
        if (page == SettingsPage.Root) onBackClick() else page = SettingsPage.Root
    }

    val entries = settingsHubEntries(
        onOpenPage = { page = it },
        onOpenDestination = onOpenDestination,
        onOpenActivity = onOpenActivity,
    )

    @StringRes
    val pageTitle = when (page) {
        SettingsPage.Root -> R.string.title_settings
        SettingsPage.Ui -> R.string.title_ui_settings
        SettingsPage.Vpn -> R.string.title_vpn_settings
        SettingsPage.Core -> R.string.title_core_settings
        SettingsPage.Observatory -> R.string.title_observatory_settings
        SettingsPage.Advanced -> R.string.title_advanced
        SettingsPage.Mode -> R.string.title_mode_settings
        SettingsPage.Navigation -> R.string.settings_title_navigation
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.ground),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BentoTopBar(
                title = stringResource(pageTitle),
                navigation = {
                    BentoBackButton(
                        onClick = {
                            if (page == SettingsPage.Root) onBackClick() else page = SettingsPage.Root
                        }
                    )
                },
            )
            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = c.lime,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = dockReserved)
            ) {
                when (page) {
                    SettingsPage.Root -> BentoHub(
                        entries = entries,
                        layout = layout,
                        onLayoutChange = { updated ->
                            layout = updated
                            BentoPreferences.saveSettingsTiles(updated)
                        },
                        modifier = Modifier.fillMaxSize(),
                        defaults = SettingsTileDefaults.entries,
                    )
                    SettingsPage.Ui -> SettingsUiPage(viewModel)
                    SettingsPage.Vpn -> SettingsVpnPage(viewModel)
                    SettingsPage.Core -> SettingsCorePage(viewModel)
                    SettingsPage.Observatory -> SettingsObservatoryPage(viewModel)
                    SettingsPage.Advanced -> SettingsAdvancedPage(
                        viewModel = viewModel,
                        systemVpnSettingsAvailable = systemVpnSettingsAvailable,
                        onSystemVpnSettingsClicked = onSystemVpnSettingsClicked,
                    )
                    SettingsPage.Mode -> SettingsModePage(
                        viewModel = viewModel,
                        onModeHelpClicked = onModeHelpClicked,
                    )
                    SettingsPage.Navigation -> SettingsNavigationPage()
                }
            }
        }
        BentoDock(
            tabs = dockTabs,
            current = BentoDestination.Settings,
            onSelect = { destination ->
                when (destination) {
                    BentoDestination.Settings -> page = SettingsPage.Root
                    else -> BentoNavigator.open(context, destination)
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun settingsHubEntries(
    onOpenPage: (SettingsPage) -> Unit,
    onOpenDestination: (BentoDestination) -> Unit,
    onOpenActivity: (Class<*>) -> Unit,
): List<BentoHubEntry> = listOf(
    BentoHubEntry(
        key = "ui",
        title = stringResource(R.string.title_ui_settings),
        summary = stringResource(R.string.bento_hub_summary_ui),
        iconRes = R.drawable.ic_translate_24dp,
        tone = BentoToneKind.Cyan,
        keywords = listOf("ui", "interface", "appearance", "theme", "language", "speed", "dynamic color", "night"),
        onClick = { onOpenPage(SettingsPage.Ui) },
    ),
    BentoHubEntry(
        key = "vpn",
        title = stringResource(R.string.title_vpn_settings),
        summary = stringResource(R.string.bento_hub_summary_vpn),
        iconRes = R.drawable.ic_security_24dp,
        tone = BentoToneKind.Lime,
        keywords = listOf("vpn", "dns", "ipv6", "mtu", "hev", "tun"),
        onClick = { onOpenPage(SettingsPage.Vpn) },
    ),
    BentoHubEntry(
        key = "core",
        title = stringResource(R.string.title_core_settings),
        summary = stringResource(R.string.bento_hub_summary_core),
        iconRes = R.drawable.ic_bolt_24dp,
        tone = BentoToneKind.Violet,
        keywords = listOf("core", "sniffing", "proxy", "socks", "dns", "log", "hysteria", "aether"),
        onClick = { onOpenPage(SettingsPage.Core) },
    ),
    BentoHubEntry(
        key = "observatory",
        title = stringResource(R.string.title_observatory_settings),
        summary = stringResource(R.string.bento_hub_summary_observatory),
        iconRes = R.drawable.ic_trending_up_24dp,
        tone = BentoToneKind.Blue,
        keywords = listOf("observatory", "ping", "load", "sampling", "timeout"),
        onClick = { onOpenPage(SettingsPage.Observatory) },
    ),
    BentoHubEntry(
        key = "advanced",
        title = stringResource(R.string.title_advanced),
        summary = stringResource(R.string.bento_hub_summary_advanced),
        iconRes = R.drawable.ic_settings_24dp,
        tone = BentoToneKind.Surface,
        keywords = listOf("advanced", "boot", "test", "ip api", "system vpn"),
        onClick = { onOpenPage(SettingsPage.Advanced) },
    ),
    BentoHubEntry(
        key = "mode",
        title = stringResource(R.string.title_mode_settings),
        summary = stringResource(R.string.bento_hub_summary_mode),
        iconRes = R.drawable.ic_swap_horiz_24dp,
        tone = BentoToneKind.Stage,
        keywords = listOf("mode", "vpn", "proxy", "root", "lan", "sharing"),
        onClick = { onOpenPage(SettingsPage.Mode) },
    ),
    BentoHubEntry(
        key = "subscriptions",
        title = stringResource(R.string.title_sub_setting),
        summary = stringResource(R.string.bento_hub_summary_subscriptions),
        iconRes = R.drawable.ic_subscriptions_24dp,
        tone = BentoToneKind.Blue,
        keywords = listOf("subscriptions", "groups", "update", "share"),
        onClick = { onOpenDestination(BentoDestination.Subscriptions) },
    ),
    BentoHubEntry(
        key = "routing",
        title = stringResource(R.string.routing_settings_title),
        summary = stringResource(R.string.bento_hub_summary_routing),
        iconRes = R.drawable.ic_routing_24dp,
        tone = BentoToneKind.Violet,
        keywords = listOf("routing", "rules", "ruleset", "preset", "domain"),
        onClick = { onOpenDestination(BentoDestination.Routing) },
    ),
    BentoHubEntry(
        key = "per-app",
        title = stringResource(R.string.per_app_proxy_settings),
        summary = stringResource(R.string.bento_hub_summary_per_app),
        iconRes = R.drawable.ic_per_apps_24dp,
        tone = BentoToneKind.Cyan,
        keywords = listOf("per-app", "apps", "proxy", "bypass"),
        onClick = { onOpenDestination(BentoDestination.PerApp) },
    ),
    BentoHubEntry(
        key = "resolvers",
        title = stringResource(R.string.title_resolvers),
        summary = stringResource(R.string.bento_hub_summary_resolvers),
        iconRes = R.drawable.ic_dns_24dp,
        tone = BentoToneKind.Lime,
        keywords = listOf("resolvers", "resolver", "dns", "whitedns"),
        onClick = { onOpenDestination(BentoDestination.Resolvers) },
    ),
    BentoHubEntry(
        key = "thefeed",
        title = stringResource(R.string.title_thefeed),
        summary = stringResource(R.string.bento_hub_summary_thefeed),
        iconRes = R.drawable.ic_thefeed_24dp,
        tone = BentoToneKind.Pink,
        keywords = listOf("thefeed", "feed", "profiles"),
        onClick = { onOpenDestination(BentoDestination.Thefeed) },
    ),
    BentoHubEntry(
        key = "user-assets",
        title = stringResource(R.string.title_user_asset_setting),
        summary = stringResource(R.string.bento_hub_summary_user_assets),
        iconRes = R.drawable.ic_file_24dp,
        tone = BentoToneKind.Surface,
        keywords = listOf("user assets", "files", "assets"),
        onClick = { onOpenActivity(UserAssetActivity::class.java) },
    ),
    BentoHubEntry(
        key = "logcat",
        title = stringResource(R.string.title_logcat),
        summary = stringResource(R.string.bento_hub_summary_logcat),
        iconRes = R.drawable.ic_logcat_24dp,
        tone = BentoToneKind.Surface,
        keywords = listOf("logcat", "logs", "debug"),
        onClick = { onOpenActivity(LogcatActivity::class.java) },
    ),
    BentoHubEntry(
        key = "check-update",
        title = stringResource(R.string.update_check_for_update),
        summary = stringResource(R.string.bento_hub_summary_check_update),
        iconRes = R.drawable.ic_check_update_24dp,
        tone = BentoToneKind.Cyan,
        keywords = listOf("update", "check update", "release", "version"),
        onClick = { onOpenActivity(CheckUpdateActivity::class.java) },
    ),
    BentoHubEntry(
        key = "backup-restore",
        title = stringResource(R.string.title_configuration_backup_restore),
        summary = stringResource(R.string.bento_hub_summary_backup_restore),
        iconRes = R.drawable.ic_restore_24dp,
        tone = BentoToneKind.Coral,
        keywords = listOf("backup", "restore", "export", "import"),
        onClick = { onOpenActivity(BackupActivity::class.java) },
    ),
    BentoHubEntry(
        key = "about",
        title = stringResource(R.string.title_about),
        summary = stringResource(R.string.bento_hub_summary_about),
        iconRes = R.drawable.ic_about_24dp,
        tone = BentoToneKind.Pink,
        keywords = listOf("about", "credits", "license", "version"),
        onClick = { onOpenActivity(AboutActivity::class.java) },
    ),
    BentoHubEntry(
        key = "navigation",
        title = stringResource(R.string.settings_title_navigation),
        summary = stringResource(R.string.bento_hub_summary_navigation),
        iconRes = R.drawable.ic_layers_24dp,
        tone = BentoToneKind.Surface,
        keywords = listOf("navigation", "dock", "tabs", "bar"),
        onClick = { onOpenPage(SettingsPage.Navigation) },
    ),
)

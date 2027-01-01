package com.v2ray.ang.ui.mobile.main.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.extension.isComplexType
import com.v2ray.ang.ui.mobile.compose.AppDropdownMenuItems
import com.v2ray.ang.ui.mobile.compose.SelectListDialog
import com.v2ray.ang.ui.mobile.main.MainAction

internal enum class ImportMenuAction(
    @StringRes val labelRes: Int,
    val action: MainAction,
    @DrawableRes val iconRes: Int
) {
    QRCode(R.string.menu_item_import_config_qrcode, MainAction.ImportQRcode, R.drawable.ic_qr_code_2_24dp),
    Clipboard(R.string.menu_item_import_config_clipboard, MainAction.ImportClipboard, R.drawable.ic_content_paste_24dp),
    LocalFile(R.string.menu_item_import_config_local, MainAction.ImportConfigLocal, R.drawable.ic_folder_24dp),
    PolicyGroup(R.string.menu_item_import_config_policy_group, MainAction.ImportManually(EConfigType.POLICYGROUP.value), R.drawable.ic_policy_24dp),
    ProxyChain(R.string.menu_item_import_config_proxy_chain, MainAction.ImportManually(EConfigType.PROXYCHAIN.value), R.drawable.ic_link_24dp),
    Vmess(R.string.menu_item_import_config_manually_vmess, MainAction.ImportManually(EConfigType.VMESS.value), R.drawable.ic_bolt_24dp),
    Vless(R.string.menu_item_import_config_manually_vless, MainAction.ImportManually(EConfigType.VLESS.value), R.drawable.ic_layers_24dp),
    Shadowsocks(R.string.menu_item_import_config_manually_ss, MainAction.ImportManually(EConfigType.SHADOWSOCKS.value), R.drawable.ic_vpn_key_24dp),
    Socks(R.string.menu_item_import_config_manually_socks, MainAction.ImportManually(EConfigType.SOCKS.value), R.drawable.ic_swap_horiz_24dp),
    Http(R.string.menu_item_import_config_manually_http, MainAction.ImportManually(EConfigType.HTTP.value), R.drawable.ic_public_24dp),
    Trojan(R.string.menu_item_import_config_manually_trojan, MainAction.ImportManually(EConfigType.TROJAN.value), R.drawable.ic_security_24dp),
    WireGuard(R.string.menu_item_import_config_manually_wireguard, MainAction.ImportManually(EConfigType.WIREGUARD.value), R.drawable.ic_lock_24dp),
    Hysteria2(R.string.menu_item_import_config_manually_hysteria2, MainAction.ImportManually(EConfigType.HYSTERIA2.value), R.drawable.ic_trending_up_24dp),
    Masque(R.string.menu_item_import_config_manually_masque, MainAction.ImportManually(EConfigType.MASQUE.value), R.drawable.ic_layers_24dp),
    Aether(R.string.menu_item_import_config_manually_aether, MainAction.ImportManually(EConfigType.AETHER.value), R.drawable.ic_cloud_24dp),
    MasterDNS(R.string.menu_add_dns_master, MainAction.ImportManually(EConfigType.MASTERDNS.value), R.drawable.ic_dns_24dp),
    StormDNS(R.string.menu_add_dns_storm, MainAction.ImportManually(EConfigType.STORMDNS.value), R.drawable.ic_dns_24dp),
    CottenDNS(R.string.menu_add_dns_cotten, MainAction.ImportManually(EConfigType.COTTENDNS.value), R.drawable.ic_dns_24dp),
    Soar(R.string.menu_add_dns_soar, MainAction.ImportManually(EConfigType.SOAR.value), R.drawable.ic_dns_24dp)
}

enum class MainMoreMenuAction(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int
) {
    RestartService(R.string.title_service_restart, R.drawable.ic_refresh_24dp),
    DeleteAll(R.string.title_del_all_config, R.drawable.ic_clear_all_24dp),
    DeleteDuplicate(R.string.title_del_duplicate_config, R.drawable.ic_copy),
    DeleteInvalid(R.string.title_del_invalid_config, R.drawable.ic_delete_24dp),
    ExportAll(R.string.title_export_all, R.drawable.ic_share_24dp),
    LocateSelected(R.string.title_locate_selected_config, R.drawable.ic_my_location_24dp),
    SortByTestResults(R.string.title_sort_by_test_results, R.drawable.ic_sort_24dp),
    TestAll(R.string.title_ping_all_server, R.drawable.ic_stopwatch_24dp),
    TestAllRealPing(R.string.title_real_ping_all_server, R.drawable.ic_stopwatch_24dp),
    UpdateSubscriptions(R.string.title_sub_update, R.drawable.ic_cloud_download_24dp),
    UpdateSubscriptionsMore(R.string.title_sub_update_more, R.drawable.ic_cloud_download_24dp)
}

internal enum class ServerMenuAction(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val isShareAction: Boolean,
    val supportsComplexProfiles: Boolean,
) {
    ShareQRCode(R.string.share_method_qrcode, R.drawable.ic_qr_code_2_24dp, isShareAction = true, supportsComplexProfiles = false),
    ShareClipboard(R.string.share_method_clipboard, R.drawable.ic_content_paste_24dp, isShareAction = true, supportsComplexProfiles = false),
    ShareFullContent(R.string.share_method_full_content, R.drawable.ic_description_24dp, isShareAction = true, supportsComplexProfiles = true),
    Edit(R.string.action_edit, R.drawable.ic_edit_24dp, isShareAction = false, supportsComplexProfiles = true),
    Delete(R.string.action_delete, R.drawable.ic_delete_24dp, isShareAction = false, supportsComplexProfiles = true),
}

internal fun serverMenuActions(
    isComplexProfile: Boolean,
    includeManagementActions: Boolean,
): List<ServerMenuAction> = ServerMenuAction.entries.filter { action ->
    (includeManagementActions || action.isShareAction) && (!isComplexProfile || action.supportsComplexProfiles)
}

@Composable
fun ImportMenuContent(onAction: (MainAction) -> Unit) = AppDropdownMenuItems(
    items = ImportMenuAction.entries,
    labelRes = { it.labelRes },
    onSelected = { onAction(it.action) },
    iconRes = { it.iconRes }
)

@Composable
fun MoreMenuContent(onSelected: (MainMoreMenuAction) -> Unit) = AppDropdownMenuItems(
    items = MainMoreMenuAction.entries,
    labelRes = { it.labelRes },
    onSelected = onSelected,
    iconRes = { it.iconRes }
)

@Composable
fun ShareMethodDialog(
    guid: String,
    profile: ProfileItem,
    more: Boolean,
    onDismiss: () -> Unit,
    onAction: (MainAction) -> Unit,
    onRemove: (String, String) -> Unit,
) {
    val menuActions = serverMenuActions(
        isComplexProfile = profile.configType.isComplexType(),
        includeManagementActions = more,
    )
    SelectListDialog(
        options = menuActions,
        optionText = { stringResource(it.labelRes) },
        onSelected = { action ->
            onDismiss()
            action.dispatch(guid, profile, onAction, onRemove)
        },
        onDismiss = onDismiss,
        optionIcon = { it.iconRes }
    )
}

internal fun ServerMenuAction.dispatch(guid: String, profile: ProfileItem, onAction: (MainAction) -> Unit, onRemove: (String, String) -> Unit) {
    when (this) {
        ServerMenuAction.ShareQRCode -> onAction(MainAction.ShareQRCode(guid))
        ServerMenuAction.ShareClipboard -> onAction(MainAction.ShareClipboard(guid))
        ServerMenuAction.ShareFullContent -> onAction(MainAction.ShareFullContent(guid))
        ServerMenuAction.Edit -> onAction(MainAction.EditServer(guid, profile))
        ServerMenuAction.Delete -> onRemove(guid, profile.remarks)
    }
}

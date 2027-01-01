package com.v2ray.ang.ui.mobile.main.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.ui.mobile.main.MainAction

/** Levels of the `+` menu; every change happens inside the same dropdown, no nested menus. */
internal enum class AddMenuLevel { ROOT, IMPORT, MANUAL_CATEGORIES, MANUAL_ITEMS }

/** Categories of the manual add submenu. */
internal enum class AddMenuCategory(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    PROTOCOLS(R.string.menu_add_category_proxy, R.drawable.ic_swap_horiz_24dp),
    STRUCTURES(R.string.menu_add_category_structure, R.drawable.ic_policy_24dp),
    AETHER(R.string.menu_add_category_aether, R.drawable.ic_cloud_24dp),
    UAC(R.string.menu_add_category_uac, R.drawable.ic_security_24dp),
    DNS(R.string.menu_add_category_dns, R.drawable.ic_dns_24dp),
}

internal data class AddMenuScreen(
    val level: AddMenuLevel = AddMenuLevel.ROOT,
    val category: AddMenuCategory? = null,
)

internal data class AddMenuRow(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val showChevron: Boolean = false,
    val target: AddMenuScreen? = null,
    val action: MainAction? = null,
)

/**
 * The rows of the `+` menu at [screen]: Import vs Add manually, the import methods, the manual
 * categories and each category's items. Every non-root screen starts with a Back row.
 */
internal fun addMenuRows(screen: AddMenuScreen): List<AddMenuRow> = when (screen.level) {
    AddMenuLevel.ROOT -> listOf(
        AddMenuRow(
            R.string.menu_add_title_import,
            R.drawable.ic_cloud_download_24dp,
            showChevron = true,
            target = AddMenuScreen(AddMenuLevel.IMPORT),
        ),
        AddMenuRow(
            R.string.menu_add_title_manual,
            R.drawable.ic_plus_square_24dp,
            showChevron = true,
            target = AddMenuScreen(AddMenuLevel.MANUAL_CATEGORIES),
        ),
    )

    AddMenuLevel.IMPORT -> listOf(backRow(AddMenuLevel.ROOT)) + listOf(
        AddMenuRow(R.string.menu_item_import_config_qrcode, R.drawable.ic_qr_code_2_24dp, action = MainAction.ImportQRcode),
        AddMenuRow(R.string.menu_item_import_config_clipboard, R.drawable.ic_content_paste_24dp, action = MainAction.ImportClipboard),
        AddMenuRow(R.string.menu_item_import_config_local, R.drawable.ic_folder_24dp, action = MainAction.ImportConfigLocal),
    )

    AddMenuLevel.MANUAL_CATEGORIES -> listOf(backRow(AddMenuLevel.ROOT)) + AddMenuCategory.entries.map { category ->
        AddMenuRow(
            category.labelRes,
            category.iconRes,
            showChevron = true,
            target = AddMenuScreen(AddMenuLevel.MANUAL_ITEMS, category),
        )
    }

    AddMenuLevel.MANUAL_ITEMS -> listOf(backRow(AddMenuLevel.MANUAL_CATEGORIES)) +
        manualItemRows(screen.category ?: AddMenuCategory.PROTOCOLS)
}

private fun backRow(level: AddMenuLevel) = AddMenuRow(
    R.string.menu_add_back,
    R.drawable.ic_arrow_back_24dp,
    target = AddMenuScreen(level),
)

private fun manualItemRows(category: AddMenuCategory): List<AddMenuRow> = when (category) {
    AddMenuCategory.PROTOCOLS -> listOf(
        manualProtocol(R.string.menu_add_protocol_vmess, R.drawable.ic_bolt_24dp, EConfigType.VMESS),
        manualProtocol(R.string.menu_add_protocol_vless, R.drawable.ic_layers_24dp, EConfigType.VLESS),
        manualProtocol(R.string.menu_add_protocol_shadowsocks, R.drawable.ic_vpn_key_24dp, EConfigType.SHADOWSOCKS),
        manualProtocol(R.string.menu_add_protocol_socks, R.drawable.ic_swap_horiz_24dp, EConfigType.SOCKS),
        manualProtocol(R.string.menu_add_protocol_http, R.drawable.ic_public_24dp, EConfigType.HTTP),
        manualProtocol(R.string.menu_add_protocol_trojan, R.drawable.ic_security_24dp, EConfigType.TROJAN),
        manualProtocol(R.string.menu_add_protocol_wireguard, R.drawable.ic_lock_24dp, EConfigType.WIREGUARD),
        manualProtocol(R.string.menu_add_protocol_hysteria2, R.drawable.ic_trending_up_24dp, EConfigType.HYSTERIA2),
        manualProtocol(R.string.menu_add_protocol_masque, R.drawable.ic_layers_24dp, EConfigType.MASQUE),
    )

    AddMenuCategory.STRUCTURES -> listOf(
        manualProtocol(R.string.menu_add_structure_group, R.drawable.ic_policy_24dp, EConfigType.POLICYGROUP),
        manualProtocol(R.string.menu_add_structure_chain, R.drawable.ic_link_24dp, EConfigType.PROXYCHAIN),
    )

    AddMenuCategory.AETHER -> listOf(
        manualProtocol(R.string.menu_add_protocol_aether, R.drawable.ic_cloud_24dp, EConfigType.AETHER),
    )

    AddMenuCategory.UAC -> listOf(
        manualProtocol(R.string.menu_add_uac_xray, R.drawable.ic_layers_24dp, EConfigType.UAC_XRAY),
        manualProtocol(R.string.menu_add_uac_tor, R.drawable.ic_security_24dp, EConfigType.UAC_TOR),
        manualProtocol(R.string.menu_add_uac_pow, R.drawable.ic_cloud_24dp, EConfigType.UAC_POW),
        manualProtocol(R.string.menu_add_uac_direct, R.drawable.ic_bolt_24dp, EConfigType.UAC_DIRECT),
    )

    AddMenuCategory.DNS -> listOf(
        manualProtocol(R.string.menu_add_dns_master, R.drawable.ic_dns_24dp, EConfigType.MASTERDNS),
        manualProtocol(R.string.menu_add_dns_storm, R.drawable.ic_dns_24dp, EConfigType.STORMDNS),
        manualProtocol(R.string.menu_add_dns_cotten, R.drawable.ic_dns_24dp, EConfigType.COTTENDNS),
        manualProtocol(R.string.menu_add_dns_soar, R.drawable.ic_dns_24dp, EConfigType.SOAR),
    )
}

private fun manualProtocol(@StringRes labelRes: Int, @DrawableRes iconRes: Int, type: EConfigType) =
    AddMenuRow(labelRes, iconRes, action = MainAction.ImportManually(type.value))

@Composable
internal fun MainAddMenuContent(
    screen: AddMenuScreen,
    onNavigate: (AddMenuScreen) -> Unit,
    onAction: (MainAction) -> Unit,
) {
    val chevronTint = MaterialTheme.colorScheme.onSurfaceVariant
    addMenuRows(screen).forEach { row ->
        DropdownMenuItem(
            text = { Text(stringResource(row.labelRes)) },
            onClick = {
                row.target?.let(onNavigate)
                row.action?.let(onAction)
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(row.iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingIcon = if (row.showChevron) {
                {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right_24dp),
                        contentDescription = null,
                        tint = chevronTint,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else null,
        )
    }
}

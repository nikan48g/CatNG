package com.v2ray.ang.ui.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.RulesetItem
import com.v2ray.ang.enums.RoutingType
import com.v2ray.ang.helper.QRCodeScanContract
import com.v2ray.ang.ui.bento.Bento
import com.v2ray.ang.ui.bento.BentoCard
import com.v2ray.ang.ui.bento.BentoDestination
import com.v2ray.ang.ui.bento.BentoDock
import com.v2ray.ang.ui.bento.BentoDockReservedHeight
import com.v2ray.ang.ui.bento.BentoIconButton
import com.v2ray.ang.ui.bento.BentoNavigator
import com.v2ray.ang.ui.bento.BentoSectionTitle
import com.v2ray.ang.ui.bento.BentoShapes
import com.v2ray.ang.ui.bento.rememberBentoDockTabs
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppDropdownMenuItems
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.ReorderableListItem
import com.v2ray.ang.ui.mobile.compose.SelectListDialog
import com.v2ray.ang.ui.mobile.compose.SettingsListItem
import com.v2ray.ang.ui.mobile.compose.colorConfigType
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.vm.RoutingSettingsViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import com.v2ray.ang.vm.RoutingEditRepository

private enum class RoutingMenuAction(@StringRes val labelRes: Int, @DrawableRes val iconRes: Int) {
    ImportPredefined(R.string.routing_settings_import_predefined_rulesets, R.drawable.ic_policy_24dp),
    ImportClipboard(R.string.routing_settings_import_rulesets_from_clipboard, R.drawable.ic_content_paste_24dp),
    ImportQRCode(R.string.routing_settings_import_rulesets_from_qrcode, R.drawable.ic_qr_code_2_24dp),
    ExportClipboard(R.string.routing_settings_export_rulesets_to_clipboard, R.drawable.ic_share_24dp)
}

private enum class RoutingPreset(val type: RoutingType, @StringRes val labelRes: Int, @DrawableRes val iconRes: Int) {
    ChinaWhitelist(RoutingType.WHITE, R.string.routing_preset_china_whitelist, R.drawable.ic_public_24dp),
    ChinaBlacklist(RoutingType.BLACK, R.string.routing_preset_china_blacklist, R.drawable.ic_public_24dp),
    Global(RoutingType.GLOBAL, R.string.routing_preset_global, R.drawable.ic_public_24dp),
    IranWhitelist(RoutingType.WHITE_IRAN, R.string.routing_preset_iran_whitelist, R.drawable.ic_public_24dp),
    RussiaWhitelist(RoutingType.WHITE_RUSSIA, R.string.routing_preset_russia_whitelist, R.drawable.ic_public_24dp)
}

class RoutingSettingActivity : BaseComponentActivity() {
    private val viewModel: RoutingSettingsViewModel by viewModels {
        viewModelFactory {
            initializer { RoutingSettingsViewModel(application, RoutingEditRepository()) }
        }
    }
    private val qrScanner = registerForActivityResult(QRCodeScanContract()) { text ->
        if (text != null) viewModel.importRulesets(text)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    @Composable
    override fun ScreenContent() {
        RoutingSettingScreen(
            viewModel = viewModel,
            onBackClick = { finish() },
            onAddRule = { startActivity(Intent(this, RoutingEditActivity::class.java)) },
            onEditRule = { position, id ->
                // PattNG: with the rule's id, by which the editor finds it, the list's order having maybe changed since.
                startActivity(Intent(this, RoutingEditActivity::class.java).putExtra("position", position).putExtra(EXTRA_RULE_ID, id))
            },
            onDomainStrategySelected = { value -> viewModel.setDomainStrategy(value) },
            onImportPredefined = { type -> viewModel.importPredefined(type) },
            onImportClipboard = { viewModel.importFromClipboard() },
            onImportQRcode = { qrScanner.launch(Unit) },
            onExportClipboard = { viewModel.exportToClipboard() }
        )
    }

    override fun onResume() {
        super.onResume()
        com.v2ray.ang.ui.bento.BentoPendingSettings.applyPendingRestart(this)
        viewModel.reload()
    }
}

@Composable
fun RoutingSettingScreen(
    viewModel: RoutingSettingsViewModel,
    onBackClick: () -> Unit,
    onAddRule: () -> Unit,
    onEditRule: (position: Int, id: String) -> Unit,
    onDomainStrategySelected: (String) -> Unit,
    onImportPredefined: (RoutingType) -> Unit,
    onImportClipboard: () -> Unit,
    onImportQRcode: () -> Unit,
    onExportClipboard: () -> Unit
) {
    val rulesets by viewModel.rulesetsFlow.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val domainStrategy by viewModel.domainStrategy.collectAsStateWithLifecycle()
    var showMenu by remember { mutableStateOf(false) }
    var showPresetDialog by remember { mutableStateOf(false) }

    val domainStrategies = stringArrayResource(R.array.routing_domain_strategy).toList()
    val context = LocalContext.current
    val c = Bento.colors
    val dockTabs = rememberBentoDockTabs()
    val dockReserved = BentoDockReservedHeight()
    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        // Lazy list indices include the preceding non-rule content, so resolve the stable rule keys.
        // PattNG: by the ids, which the view model finds in the list it holds.
        viewModel.move(from.key as? String ?: return@rememberReorderableLazyListState, to.key as? String ?: return@rememberReorderableLazyListState)
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.routing_settings_title),
                onBackClick = onBackClick,
                isLoading = isLoading,
                actions = {
                    BentoIconButton(
                        iconRes = R.drawable.ic_add_plain_24dp,
                        label = stringResource(R.string.acc_add_rule),
                        onClick = onAddRule,
                        container = c.surface,
                        content = c.ink,
                        enabled = !isLoading,
                    )
                    Box {
                        BentoIconButton(
                            iconRes = R.drawable.ic_more_vert_24dp,
                            label = stringResource(R.string.acc_more),
                            onClick = { showMenu = true },
                            container = c.surface,
                            content = c.ink,
                            enabled = !isLoading,
                        )
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = c.surface2
                        ) {
                            AppDropdownMenuItems(RoutingMenuAction.entries, { it.labelRes }, iconRes = { it.iconRes }) { action ->
                                showMenu = false
                                when (action) {
                                    RoutingMenuAction.ImportPredefined -> showPresetDialog = true
                                    RoutingMenuAction.ImportClipboard -> onImportClipboard()
                                    RoutingMenuAction.ImportQRCode -> onImportQRcode()
                                    RoutingMenuAction.ExportClipboard -> onExportClipboard()
                                }
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = lazyListState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScrollbar(lazyListState),
            contentPadding = PaddingValues(bottom = dockReserved)
        ) {
            item(key = "domain_strategy") {
                SettingsListItem(
                    title = stringResource(R.string.routing_settings_domain_strategy),
                    entries = domainStrategies,
                    values = domainStrategies,
                    selectedValue = domainStrategy,
                    onSelected = { onDomainStrategySelected(it) }
                )
            }
            item {
                BentoSectionTitle(
                    text = stringResource(R.string.routing_settings_rule_title),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
                )
            }

            itemsIndexed(
                items = rulesets,
                key = { _, ruleset -> ruleset.id }
            ) { index, ruleset ->
                ReorderableItem(reorderableState, key = ruleset.id, enabled = !isLoading) { isDragging ->
                    ReorderableListItem(
                        scope = this,
                        isDragging = isDragging,
                        dragEnabled = !isLoading
                    ) {
                        RoutingRulesetItem(
                            ruleset = ruleset,
                            enabled = !isLoading,
                            onEdit = { onEditRule(index, ruleset.id) },
                            onEnabledChange = { checked ->
                                viewModel.update(ruleset.copy(enabled = checked))
                            }
                        )
                    }
                }
            }
        }
    }
        BentoDock(
            tabs = dockTabs,
            current = BentoDestination.Routing,
            onSelect = { destination ->
                if (destination != BentoDestination.Routing) {
                    BentoNavigator.open(context, destination)
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }


    if (showPresetDialog) {
        SelectListDialog(
            title = stringResource(R.string.routing_settings_import_predefined_rulesets),
            options = RoutingPreset.entries,
            optionText = { stringResource(it.labelRes) },
            onSelected = { preset ->
                showPresetDialog = false
                onImportPredefined(preset.type)
            },
            onDismiss = { showPresetDialog = false },
            optionIcon = { it.iconRes }
        )
    }
}

@Composable
private fun RoutingRulesetItem(
    ruleset: RulesetItem,
    enabled: Boolean,
    onEdit: () -> Unit,
    onEnabledChange: (Boolean) -> Unit
) {
    val c = Bento.colors
    BentoCard(
        tone = c.surfaceTone,
        shape = BentoShapes.small(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ruleset.remarks ?: "",
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (ruleset.locked == true) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            painter = painterResource(R.drawable.ic_lock_24dp),
                            contentDescription = stringResource(R.string.acc_locked),
                            modifier = Modifier.size(16.dp),
                            tint = c.muted
                        )
                    }
                }
                val domainIpInfo = (ruleset.domain ?: ruleset.ip ?: ruleset.process ?: ruleset.port)?.toString() ?: ""
                if (domainIpInfo.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = domainIpInfo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!ruleset.outboundTag.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = ruleset.outboundTag,
                        style = MaterialTheme.typography.labelMedium,
                        color = colorConfigType
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(start = 8.dp)
            ) {
                BentoIconButton(
                    iconRes = R.drawable.ic_edit_24dp,
                    label = stringResource(R.string.acc_edit),
                    onClick = onEdit,
                    container = Color.Transparent,
                    content = c.muted,
                    size = 38.dp,
                    enabled = enabled,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Switch(
                    checked = ruleset.enabled ?: false,
                    onCheckedChange = onEnabledChange,
                    enabled = enabled,
                    modifier = Modifier.scale(0.7f),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                        checkedTrackColor = MaterialTheme.colorScheme.secondary
                    )
                )
            }
        }
    }
}

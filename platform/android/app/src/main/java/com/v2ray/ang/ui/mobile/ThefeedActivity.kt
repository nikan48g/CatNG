package com.v2ray.ang.ui.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.core.thefeed.ThefeedConfig
import com.v2ray.ang.core.thefeed.ThefeedProfile
import com.v2ray.ang.core.thefeed.ThefeedUri
import com.v2ray.ang.extension.toastError
import com.v2ray.ang.helper.QRCodeScanContract
import com.v2ray.ang.ui.bento.Bento
import com.v2ray.ang.ui.bento.BentoBadge
import com.v2ray.ang.ui.bento.BentoCard
import com.v2ray.ang.ui.bento.BentoDestination
import com.v2ray.ang.ui.bento.BentoDock
import com.v2ray.ang.ui.bento.BentoDockReservedHeight
import com.v2ray.ang.ui.bento.BentoIconButton
import com.v2ray.ang.ui.bento.BentoNavigator
import com.v2ray.ang.ui.bento.BentoPill
import com.v2ray.ang.ui.bento.BentoSectionTitle
import com.v2ray.ang.ui.bento.BentoShapes
import com.v2ray.ang.ui.bento.BentoTone
import com.v2ray.ang.ui.bento.rememberBentoDockTabs
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.DeleteConfirmDialog
import com.v2ray.ang.ui.mobile.compose.QRCodeDialog
import com.v2ray.ang.ui.mobile.compose.SelectListDialog
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.util.Utils
import com.v2ray.ang.vm.ThefeedViewModel

private const val NEW_PROFILE_ID = "__new__"

private enum class ThefeedShareAction(@StringRes val labelRes: Int, @DrawableRes val iconRes: Int) {
    QRCode(R.string.thefeed_share_qr, R.drawable.ic_qr_code_2_24dp),
    Clipboard(R.string.thefeed_share_clipboard, R.drawable.ic_content_paste_24dp)
}

/** Native management screen for Thefeed profiles; the full reader lives in [ThefeedReaderActivity]. */
class ThefeedActivity : BaseComponentActivity() {
    private val viewModel: ThefeedViewModel by viewModels { ThefeedViewModel.Factory }

    private val qrScanner = registerForActivityResult(QRCodeScanContract()) { text ->
        if (!text.isNullOrBlank()) viewModel.importFromText(text)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    @Composable
    override fun ScreenContent() {
        ThefeedScreen(
            viewModel = viewModel,
            onBackClick = { finish() },
            onOpenFeed = { startActivity(Intent(this, ThefeedReaderActivity::class.java)) },
            onScanQr = { qrScanner.launch(Unit) },
        )
    }

    override fun onResume() {
        super.onResume()
        com.v2ray.ang.ui.bento.BentoPendingSettings.applyPendingRestart(this)
        viewModel.reload()
    }
}

@Composable
private fun ThefeedScreen(
    viewModel: ThefeedViewModel,
    onBackClick: () -> Unit,
    onOpenFeed: () -> Unit,
    onScanQr: () -> Unit,
) {
    val context = LocalContext.current
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val loadError by viewModel.loadError.collectAsStateWithLifecycle()
    val qrCode by viewModel.qrCode.collectAsStateWithLifecycle()
    val resolverPrompt by viewModel.resolverPrompt.collectAsStateWithLifecycle()

    var showMenu by remember { mutableStateOf(false) }
    var editorTarget by rememberSaveable { mutableStateOf("") }
    var shareTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteTargetId by rememberSaveable { mutableStateOf<String?>(null) }

    val c = Bento.colors
    val dockTabs = rememberBentoDockTabs()
    val dockReserved = BentoDockReservedHeight()
    val list = profiles
    val items = list?.items.orEmpty()
    val editorProfile = if (editorTarget == NEW_PROFILE_ID) null else items.firstOrNull { it.id == editorTarget }
    val showEditor = editorTarget.isNotEmpty() && (editorTarget == NEW_PROFILE_ID || editorProfile != null)

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0),
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.title_thefeed),
                    onBackClick = onBackClick,
                    isLoading = loading || busy,
                    actions = {
                        BentoIconButton(
                            iconRes = R.drawable.ic_add_plain_24dp,
                            label = stringResource(R.string.thefeed_add_profile),
                            onClick = { editorTarget = NEW_PROFILE_ID },
                            container = c.surface,
                            content = c.ink,
                        )
                        Box {
                            BentoIconButton(
                                iconRes = R.drawable.ic_more_vert_24dp,
                                label = stringResource(R.string.acc_more),
                                onClick = { showMenu = true },
                                container = c.surface,
                                content = c.ink,
                            )
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                containerColor = c.surface2,
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.thefeed_import_clipboard)) },
                                    onClick = {
                                        showMenu = false
                                        val text = Utils.getClipboard(context)
                                        if (text.isBlank()) {
                                            context.toastError(R.string.thefeed_clipboard_empty)
                                        } else {
                                            viewModel.importFromText(text)
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.thefeed_import_qr)) },
                                    onClick = {
                                        showMenu = false
                                        onScanQr()
                                    }
                                )
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(bottom = dockReserved)
            ) {
                when {
                    list == null && loading -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = c.lime)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.thefeed_starting),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.muted
                            )
                        }
                    }

                    list == null -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.thefeed_start_failed),
                                style = MaterialTheme.typography.titleMedium,
                                color = c.ink
                            )
                            if (!loadError.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = loadError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.muted,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = viewModel::reload) {
                                Text(stringResource(R.string.thefeed_retry))
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 4.dp,
                                bottom = 12.dp,
                            )
                        ) {
                            item(key = "open") {
                                OpenFeedCard(onClick = onOpenFeed)
                            }
                            if (items.isEmpty()) {
                                item(key = "empty") { EmptyThefeedState() }
                            } else {
                                item(key = "label") {
                                    BentoSectionTitle(
                                        text = stringResource(R.string.thefeed_profiles_title),
                                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp),
                                    )
                                }
                                itemsIndexed(items = items, key = { _, profile -> profile.id }) { _, profile ->
                                    ThefeedProfileRow(
                                        profile = profile,
                                        active = profile.id == list.activeId,
                                        enabled = !busy,
                                        onActivate = { viewModel.activateProfile(profile.id) },
                                        onEdit = { editorTarget = profile.id },
                                        onShare = { shareTargetId = profile.id },
                                        onDelete = { deleteTargetId = profile.id },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        BentoDock(
            tabs = dockTabs,
            current = BentoDestination.Thefeed,
            onSelect = { destination ->
                if (destination != BentoDestination.Thefeed) {
                    BentoNavigator.open(context, destination)
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
    if (showEditor) {
        ThefeedProfileDialog(
            existing = editorProfile,
            saving = busy,
            onDismiss = { editorTarget = "" },
            onSave = { profile, isEdit, done -> viewModel.saveProfile(profile, isEdit) { ok -> done(ok) } },
        )
    }

    shareTargetId?.let { id ->
        val profile = items.firstOrNull { it.id == id }
        if (profile != null) {
            SelectListDialog(
                options = ThefeedShareAction.entries,
                optionText = { stringResource(it.labelRes) },
                onSelected = { action ->
                    shareTargetId = null
                    when (action) {
                        ThefeedShareAction.QRCode -> viewModel.shareQrCode(profile)
                        ThefeedShareAction.Clipboard -> viewModel.shareClipboard(profile)
                    }
                },
                onDismiss = { shareTargetId = null },
                optionIcon = { it.iconRes },
            )
        }
    }

    deleteTargetId?.let { id ->
        val profile = items.firstOrNull { it.id == id }
        if (profile != null) {
            DeleteConfirmDialog(
                message = stringResource(R.string.thefeed_delete_confirm),
                itemName = profile.displayName,
                onConfirm = {
                    deleteTargetId = null
                    viewModel.deleteProfile(id)
                },
                onDismiss = { deleteTargetId = null },
            )
        }
    }

    resolverPrompt?.let { parsed ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelResolverPrompt() },
            title = { Text(stringResource(R.string.thefeed_import_resolvers_title)) },
            text = {
                Text(
                    stringResource(R.string.thefeed_import_resolvers, parsed.resolvers.size),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.finishImport(parsed, addResolvers = true) }) {
                    Text(stringResource(R.string.thefeed_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.finishImport(parsed, addResolvers = false) }) {
                    Text(stringResource(R.string.thefeed_no))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }

    if (qrCode != null) {
        QRCodeDialog(
            bitmap = qrCode,
            onDismiss = viewModel::dismissQrCode,
        )
    }
}

@Composable
private fun OpenFeedCard(onClick: () -> Unit) {
    val c = Bento.colors
    BentoCard(
        tone = c.homeTone,
        shape = BentoShapes.card(),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BentoBadge(
                iconRes = R.drawable.ic_thefeed_24dp,
                container = c.stage,
                content = c.goodOnStage,
                size = 46.dp,
                shape = RoundedCornerShape(15.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.thefeed_open_feed),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.ink
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.thefeed_open_feed_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            BentoBadge(
                iconRes = R.drawable.ic_play_24dp,
                container = c.lime,
                content = c.onLime,
                size = 38.dp,
                shape = RoundedCornerShape(19.dp),
            )
        }
    }
}

@Composable
private fun EmptyThefeedState() {
    val c = Bento.colors
    BentoCard(
        tone = c.surfaceTone,
        shape = BentoShapes.card(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BentoBadge(
                iconRes = R.drawable.ic_thefeed_24dp,
                container = c.surface2,
                content = c.muted,
                size = 64.dp,
                shape = RoundedCornerShape(22.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.thefeed_no_profiles),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.ink
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.thefeed_no_profiles_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ThefeedProfileRow(
    profile: ThefeedProfile,
    active: Boolean,
    enabled: Boolean,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = Bento.colors
    BentoCard(
        tone = if (active) BentoTone(c.selected, c.ink) else c.surfaceTone,
        shape = BentoShapes.small(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        onClick = if (enabled) onActivate else null,
        contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (active) c.stage else c.surface2),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = profile.displayName.trim().take(1).ifEmpty { "?" }.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) c.goodOnStage else c.muted
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (active) {
                        Spacer(Modifier.width(8.dp))
                        BentoPill(
                            text = stringResource(R.string.thefeed_active),
                            container = c.lime,
                            content = c.onLime,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = profile.config.domain,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (ThefeedUri.serverKeyState(profile.config.serverKey) == ThefeedUri.ServerKeyState.INVALID) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.thefeed_invalid_server_key_short),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.bad,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThefeedRowAction(R.drawable.ic_share_24dp, R.string.thefeed_share_profile, enabled, onShare)
            ThefeedRowAction(R.drawable.ic_edit_24dp, R.string.acc_edit, enabled, onEdit)
            ThefeedRowAction(R.drawable.ic_delete_24dp, R.string.acc_delete, enabled, onDelete)
        }
    }
}

@Composable
private fun ThefeedRowAction(
    @DrawableRes iconRes: Int,
    @StringRes labelRes: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    BentoIconButton(
        iconRes = iconRes,
        label = stringResource(labelRes),
        onClick = onClick,
        container = Color.Transparent,
        content = Bento.colors.muted,
        size = 38.dp,
        enabled = enabled,
    )
}

@Composable
private fun ThefeedProfileDialog(
    existing: ThefeedProfile?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (ThefeedProfile, Boolean, (Boolean) -> Unit) -> Unit,
) {
    val isEdit = existing != null
    var nickname by rememberSaveable { mutableStateOf(existing?.nickname.orEmpty()) }
    var domain by rememberSaveable { mutableStateOf(existing?.config?.domain.orEmpty()) }
    var key by rememberSaveable { mutableStateOf(existing?.config?.key.orEmpty()) }
    var serverKey by rememberSaveable { mutableStateOf(existing?.config?.serverKeyOrEmpty.orEmpty()) }
    var extraDomains by rememberSaveable {
        mutableStateOf(existing?.config?.extraDomainsOrEmpty?.joinToString(", ").orEmpty())
    }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    val requiredMsg = stringResource(R.string.thefeed_domain_required)
    val invalidDomainMsg = stringResource(R.string.thefeed_domain_invalid)
    val invalidServerKeyMsg = stringResource(R.string.thefeed_server_key_invalid)

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = {
            Text(
                stringResource(
                    if (isEdit) R.string.thefeed_edit_profile else R.string.thefeed_add_profile
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThefeedDialogField(
                    label = stringResource(R.string.thefeed_field_nickname),
                    value = nickname,
                    onValueChange = { nickname = it },
                    enabled = !saving
                )
                ThefeedDialogField(
                    label = stringResource(R.string.thefeed_field_domain),
                    value = domain,
                    onValueChange = { domain = it },
                    enabled = !saving,
                    keyboardType = KeyboardType.Uri
                )
                ThefeedDialogField(
                    label = stringResource(R.string.thefeed_field_key),
                    value = key,
                    onValueChange = { key = it },
                    enabled = !saving,
                    keyboardType = KeyboardType.Password
                )
                ThefeedDialogField(
                    label = stringResource(R.string.thefeed_field_server_key),
                    value = serverKey,
                    onValueChange = { serverKey = it },
                    enabled = !saving,
                    keyboardType = KeyboardType.Password
                )
                ThefeedDialogField(
                    label = stringResource(R.string.thefeed_field_extra_domains),
                    value = extraDomains,
                    onValueChange = { extraDomains = it },
                    enabled = !saving,
                    keyboardType = KeyboardType.Uri
                )
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving,
                onClick = {
                    val d = domain.trim()
                    val k = key
                    val sk = serverKey.trim()
                    val extras = extraDomains.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    error = when {
                        d.isEmpty() || k.isEmpty() -> requiredMsg
                        !ThefeedUri.validDomain(d) || extras.any { !ThefeedUri.validDomain(it) } -> invalidDomainMsg
                        ThefeedUri.serverKeyState(sk) == ThefeedUri.ServerKeyState.INVALID -> invalidServerKeyMsg
                        else -> null
                    }
                    if (error == null) {
                        val base = existing?.config
                        val config = ThefeedConfig(
                            domain = d,
                            extraDomains = extras.takeIf { it.isNotEmpty() },
                            key = k,
                            serverKey = sk.ifEmpty { null },
                            queryMode = base?.queryMode?.takeIf { it.isNotBlank() } ?: "single",
                            rateLimit = base?.rateLimit?.takeIf { it > 0.0 } ?: 6.0,
                            timeout = base?.timeout,
                            scatter = base?.scatter,
                            autoScan = base?.autoScan,
                        )
                        val profile = ThefeedProfile(
                            id = existing?.id.orEmpty(),
                            nickname = ThefeedUri.sanitizeNickname(nickname).ifEmpty { d },
                            config = config,
                        )
                        onSave(profile, isEdit) { ok -> if (ok) onDismiss() }
                    }
                }
            ) {
                Text(stringResource(R.string.acc_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
    )
}

@Composable
private fun ThefeedDialogField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            cursorColor = MaterialTheme.colorScheme.secondary,
            selectionColors = TextSelectionColors(
                handleColor = MaterialTheme.colorScheme.secondary,
                backgroundColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
            )
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

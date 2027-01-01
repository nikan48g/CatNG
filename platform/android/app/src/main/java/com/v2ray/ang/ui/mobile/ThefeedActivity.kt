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
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.DeleteConfirmDialog
import com.v2ray.ang.ui.mobile.compose.ItemDivider
import com.v2ray.ang.ui.mobile.compose.NavigationBarsBottomPadding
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

    val list = profiles
    val items = list?.items.orEmpty()
    val editorProfile = if (editorTarget == NEW_PROFILE_ID) null else items.firstOrNull { it.id == editorTarget }
    val showEditor = editorTarget.isNotEmpty() && (editorTarget == NEW_PROFILE_ID || editorProfile != null)

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.title_thefeed),
                onBackClick = onBackClick,
                isLoading = loading || busy,
                actions = {
                    IconButton(onClick = { editorTarget = NEW_PROFILE_ID }) {
                        Icon(
                            painterResource(R.drawable.ic_add_plain_24dp),
                            contentDescription = stringResource(R.string.thefeed_add_profile)
                        )
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                painterResource(R.drawable.ic_more_vert_24dp),
                                contentDescription = stringResource(R.string.acc_more)
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = MaterialTheme.colorScheme.surface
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
        ) {
            when {
                list == null && loading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.thefeed_starting),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!loadError.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = loadError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        contentPadding = NavigationBarsBottomPadding()
                    ) {
                        item(key = "open") {
                            OpenFeedCard(onClick = onOpenFeed)
                        }
                        if (items.isEmpty()) {
                            item(key = "empty") { EmptyThefeedState() }
                        } else {
                            item(key = "label") {
                                Text(
                                    text = stringResource(R.string.thefeed_profiles_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 4.dp)
                                )
                            }
                            itemsIndexed(items = items, key = { _, profile -> profile.id }) { index, profile ->
                                if (index > 0) ItemDivider()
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
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(shape)
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.7f), shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_thefeed_24dp),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.thefeed_open_feed),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.thefeed_open_feed_summary),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        Icon(
            painter = painterResource(R.drawable.ic_play_24dp),
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun EmptyThefeedState() {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surfaceContainerLow),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_thefeed_24dp),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.thefeed_no_profiles),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.thefeed_no_profiles_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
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
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onActivate)
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (active) colors.primaryContainer else colors.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = profile.displayName.trim().take(1).ifEmpty { "?" }.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) colors.primary else colors.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (active) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.primaryContainer)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.thefeed_active),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = colors.primary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = profile.config.domain,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (ThefeedUri.serverKeyState(profile.config.serverKey) == ThefeedUri.ServerKeyState.INVALID) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.thefeed_invalid_server_key_short),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error,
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
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(38.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = stringResource(labelRes),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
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

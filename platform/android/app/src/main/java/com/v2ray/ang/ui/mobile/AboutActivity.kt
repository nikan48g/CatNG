package com.v2ray.ang.ui.mobile

import android.content.Intent
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.ui.TranslatorsActivity
import com.v2ray.ang.ui.bento.BentoCreditBoard
import com.v2ray.ang.ui.bento.BentoCreditTile
import com.v2ray.ang.ui.bento.BentoTileSize
import com.v2ray.ang.ui.bento.BentoToneKind
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.NavigationBarsSpacer
import com.v2ray.ang.vm.AboutViewModel

class AboutActivity : BaseComponentActivity() {

    private val viewModel: AboutViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    @Composable
    override fun ScreenContent() {
        AboutScreen(
            viewModel = viewModel,
            onBackClick = { finish() },
            onTranslatorsClick = {
                startActivity(Intent(this, TranslatorsActivity::class.java))
            }
        )
    }
}

@Composable
fun AboutScreen(
    viewModel: AboutViewModel,
    onBackClick: () -> Unit,
    onTranslatorsClick: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var showOssDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.title_about),
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp)
        ) {
            AboutHeaderCard(
                versionText = viewModel.versionText,
                appIdText = viewModel.appIdText
            )

            AboutSectionLabel(stringResource(R.string.about_section_links))
            AboutCard {
                AboutLinkRow(
                    icon = painterResource(R.drawable.ic_github_24dp),
                    title = stringResource(R.string.title_source_code),
                    subtitle = "CatNG repository",
                    onClick = { viewModel.openSourceCodeUrl(context) }
                )
                AboutRowDivider()
                AboutLinkRow(
                    icon = painterResource(R.drawable.ic_feedback_24dp),
                    title = stringResource(R.string.title_pref_feedback),
                    subtitle = stringResource(R.string.about_feedback_summary),
                    onClick = { viewModel.openIssuesUrl(context) }
                )
                AboutRowDivider()
                AboutLinkRow(
                    icon = painterResource(R.drawable.ic_privacy_24dp),
                    title = stringResource(R.string.title_privacy_policy),
                    subtitle = stringResource(R.string.about_privacy_summary),
                    onClick = { viewModel.openPrivacyPolicyUrl(context) }
                )
                AboutRowDivider()
                AboutLinkRow(
                    icon = painterResource(R.drawable.ic_cloud_24dp),
                    title = stringResource(R.string.title_aether_core),
                    subtitle = stringResource(R.string.summary_aether_core),
                    onClick = { viewModel.openAetherCoreUrl(context) }
                )
                AboutRowDivider()
                AboutLinkRow(
                    icon = painterResource(R.drawable.ic_translate_24dp),
                    title = stringResource(R.string.title_translators),
                    subtitle = stringResource(R.string.about_translators_summary),
                    onClick = onTranslatorsClick
                )
                AboutRowDivider()
                AboutLinkRow(
                    icon = painterResource(R.drawable.license_24px),
                    title = stringResource(R.string.title_oss_license),
                    subtitle = stringResource(R.string.about_oss_license_summary),
                    onClick = { showOssDialog = true }
                )
            }

            AboutSectionLabel(stringResource(R.string.about_section_credits))
            Text(
                text = stringResource(R.string.about_credits_special_thanks),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                lineHeight = 18.sp,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 10.dp)
            )
            val creditTiles = listOf(
                BentoCreditTile(
                    key = "cluvexstudio",
                    title = "CluvexStudio",
                    role = stringResource(R.string.credit_cluvexstudio_role),
                    iconRes = R.drawable.ic_cloud_24dp,
                    tone = BentoToneKind.Lime,
                    size = BentoTileSize.Wide,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.CLUVEXSTUDIO_URL) },
                ),
                BentoCreditTile(
                    key = "patterniha",
                    title = "patterniha",
                    role = stringResource(R.string.credit_patterniha_role),
                    iconRes = R.drawable.ic_source_code_24dp,
                    tone = BentoToneKind.Violet,
                    size = BentoTileSize.Tall,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.PATTNG_URL) },
                ),
                BentoCreditTile(
                    key = "pattng",
                    title = "PattNG",
                    role = stringResource(R.string.credit_pattng_role),
                    iconRes = R.drawable.ic_layers_24dp,
                    tone = BentoToneKind.Stage,
                    size = BentoTileSize.Tall,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.PATTNG_URL) },
                ),
                BentoCreditTile(
                    key = "thefeed",
                    title = "Thefeed",
                    role = stringResource(R.string.credit_thefeed_role),
                    iconRes = R.drawable.ic_thefeed_24dp,
                    tone = BentoToneKind.Pink,
                    size = BentoTileSize.Wide,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.THEFEED_URL) },
                ),
                BentoCreditTile(
                    key = "uac",
                    title = "UAC SNI Spoofer",
                    role = stringResource(R.string.credit_uac_role),
                    iconRes = R.drawable.ic_security_24dp,
                    tone = BentoToneKind.Coral,
                    size = BentoTileSize.Tall,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.UAC_URL) },
                ),
                BentoCreditTile(
                    key = "masterdns",
                    title = "MasterDnsVPN",
                    role = stringResource(R.string.credit_masterdns_role),
                    iconRes = R.drawable.ic_dns_24dp,
                    tone = BentoToneKind.Blue,
                    size = BentoTileSize.Small,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.MASTERDNS_URL) },
                ),
                BentoCreditTile(
                    key = "stormdns",
                    title = "StormDNS",
                    role = stringResource(R.string.credit_stormdns_role),
                    iconRes = R.drawable.ic_dns_24dp,
                    tone = BentoToneKind.Cyan,
                    size = BentoTileSize.Small,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.STORMDNS_URL) },
                ),
                BentoCreditTile(
                    key = "cottendns",
                    title = "CottenDns",
                    role = stringResource(R.string.credit_cottendns_role),
                    iconRes = R.drawable.ic_dns_24dp,
                    tone = BentoToneKind.Violet,
                    size = BentoTileSize.Small,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.COTTENDNS_URL) },
                ),
                BentoCreditTile(
                    key = "soar",
                    title = "Soar",
                    role = stringResource(R.string.credit_soar_role),
                    iconRes = R.drawable.ic_public_24dp,
                    tone = BentoToneKind.Cyan,
                    size = BentoTileSize.Small,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.SOAR_URL) },
                ),
                BentoCreditTile(
                    key = "v2rayng",
                    title = "v2rayNG",
                    role = stringResource(R.string.credit_v2rayng_role),
                    iconRes = R.drawable.ic_bolt_24dp,
                    tone = BentoToneKind.Blue,
                    size = BentoTileSize.Wide,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.V2RAYNG_URL) },
                ),
                BentoCreditTile(
                    key = "xray",
                    title = "Xray-core",
                    role = stringResource(R.string.credit_xray_role),
                    iconRes = R.drawable.ic_bolt_24dp,
                    tone = BentoToneKind.Violet,
                    size = BentoTileSize.Tall,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.XRAY_CORE_URL) },
                ),
                BentoCreditTile(
                    key = "libxray",
                    title = "AndroidLibXrayLite",
                    role = stringResource(R.string.credit_libxray_role),
                    iconRes = R.drawable.ic_layers_24dp,
                    tone = BentoToneKind.Cyan,
                    size = BentoTileSize.Small,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.ANDROID_LIB_XRAY_LITE_URL) },
                ),
                BentoCreditTile(
                    key = "psiphon",
                    title = "Psiphon tunnel core",
                    role = stringResource(R.string.credit_psiphon_role),
                    iconRes = R.drawable.ic_public_24dp,
                    tone = BentoToneKind.Coral,
                    size = BentoTileSize.Small,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.PSIPHON_TUNNEL_CORE_URL) },
                ),
                BentoCreditTile(
                    key = "hev",
                    title = "hev-socks5-tunnel",
                    role = stringResource(R.string.credit_hev_role),
                    iconRes = R.drawable.ic_swap_horiz_24dp,
                    tone = BentoToneKind.Surface,
                    size = BentoTileSize.Small,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.HEV_SOCKS5_TUNNEL_URL) },
                ),
                BentoCreditTile(
                    key = "catng-soar",
                    title = "CatNG soar-client",
                    role = stringResource(R.string.credit_soar_client_role),
                    iconRes = R.drawable.ic_source_code_24dp,
                    tone = BentoToneKind.Surface,
                    size = BentoTileSize.Small,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.APP_URL) },
                ),
                BentoCreditTile(
                    key = "vazirmatn",
                    title = "Vazirmatn",
                    role = stringResource(R.string.credit_vazirmatn_role),
                    iconRes = R.drawable.ic_translate_24dp,
                    tone = BentoToneKind.Pink,
                    size = BentoTileSize.Small,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.VAZIRMATN_URL) },
                ),
                BentoCreditTile(
                    key = "rules-dat",
                    title = "v2ray-rules-dat",
                    role = stringResource(R.string.credit_rules_dat_role),
                    iconRes = R.drawable.ic_file_24dp,
                    tone = BentoToneKind.Surface,
                    size = BentoTileSize.Small,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.V2RAY_RULES_DAT_URL) },
                ),
                BentoCreditTile(
                    key = "loyalsoldier-geoip",
                    title = "Loyalsoldier/geoip",
                    role = stringResource(R.string.credit_geoip_loyalsoldier_role),
                    iconRes = R.drawable.ic_public_24dp,
                    tone = BentoToneKind.Blue,
                    size = BentoTileSize.Small,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.LOYALSOLDIER_GEOIP_URL) },
                ),
                BentoCreditTile(
                    key = "v2fly-geoip",
                    title = "v2fly/geoip",
                    role = stringResource(R.string.credit_geoip_v2fly_role),
                    iconRes = R.drawable.ic_public_24dp,
                    tone = BentoToneKind.Cyan,
                    size = BentoTileSize.Small,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.V2FLY_GEOIP_URL) },
                ),
                BentoCreditTile(
                    key = "v2fly-domain-list",
                    title = "v2fly/domain-list-community",
                    role = stringResource(R.string.credit_domain_list_role),
                    iconRes = R.drawable.ic_dns_24dp,
                    tone = BentoToneKind.Cyan,
                    size = BentoTileSize.Wide,
                    onClick = { viewModel.openExternalUrl(context, AppConfig.V2FLY_DOMAIN_LIST_URL) },
                ),
            )
            BentoCreditBoard(
                tiles = creditTiles,
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
            )

            Text(
                text = stringResource(R.string.about_license_note),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
            )
            NavigationBarsSpacer()
        }
    }

    if (showOssDialog) {
        var scrollOffset by rememberSaveable { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { showOssDialog = false },
            title = { Text(stringResource(R.string.title_oss_license)) },
            text = {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            restoreScrollAfterLoad(scrollOffset)
                            setOnScrollChangeListener { _, _, y, _, _ -> scrollOffset = y }
                            loadUrl("file:///android_asset/open_source_licenses.html")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 300.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = { showOssDialog = false }) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            containerColor = colors.surface,
            modifier = Modifier.padding(bottom = 60.dp)
        )
    }
}

@Composable
private fun AboutHeaderCard(
    versionText: String,
    appIdText: String
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(shape)
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.7f), shape)
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_brand_mark_24dp),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = versionText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = appIdText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.about_description),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            lineHeight = 21.sp
        )
    }
}

@Composable
private fun AboutSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 6.dp)
    )
}

@Composable
private fun AboutCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
    ) {
        content()
    }
}

@Composable
private fun AboutRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 64.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    )
}

@Composable
private fun AboutLinkRow(
    icon: Painter,
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = colors.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface
            )
            if (!subtitle.isNullOrEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            painter = painterResource(R.drawable.ic_open_in_new_24dp),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun AboutCreditRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            painter = painterResource(R.drawable.ic_open_in_new_24dp),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

private fun WebView.restoreScrollAfterLoad(offset: Int) {
    if (offset == 0) return
    webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) {
            if (newProgress != 100) return
            view.webChromeClient = null
            // WebView can still shift the scroll position between load completion and the first rendered frame.
            view.postVisualStateCallback(0, object : WebView.VisualStateCallback() {
                override fun onComplete(requestId: Long) {
                    view.scrollTo(0, offset)
                }
            })
        }
    }
}

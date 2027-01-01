package com.v2ray.ang.ui.setup

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.handler.AppLocaleManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.RegionDetection
import com.v2ray.ang.handler.RegionGuess
import com.v2ray.ang.handler.RegionNames
import com.v2ray.ang.handler.SetupPreferences
import com.v2ray.ang.handler.SetupRouting
import com.v2ray.ang.ui.bento.Bento
import com.v2ray.ang.ui.bento.BentoBadge
import com.v2ray.ang.ui.bento.BentoCard
import com.v2ray.ang.ui.bento.BentoPill
import com.v2ray.ang.ui.bento.BentoShapes
import com.v2ray.ang.ui.bento.BentoTone
import com.v2ray.ang.ui.bento.ZedBentoPalettes
import com.v2ray.ang.ui.mobile.compose.ThemeManager

private const val LAST_STEP = 4

@Composable
fun SetupFlow(
    replay: Boolean = false,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val c = Bento.colors
    var step by rememberSaveable { mutableIntStateOf(0) }

    var language by rememberSaveable {
        mutableStateOf(MmkvManager.decodeSettingsString(AppConfig.PREF_LANGUAGE, "auto") ?: "auto")
    }
    val savedRegion = remember { SetupPreferences.regionCode() }
    var region by rememberSaveable { mutableStateOf(savedRegion) }
    var picked by rememberSaveable { mutableStateOf(savedRegion.isNotBlank()) }
    var guesses by remember { mutableStateOf(RegionDetection.localGuesses(context)) }
    LaunchedEffect(Unit) {
        val network = RegionDetection.networkGuess() ?: return@LaunchedEffect
        if (guesses.none { it.code == network }) {
            guesses = guesses + RegionGuess(network, "network")
        }
    }
    val best = guesses.minByOrNull { sourceOrder(it.source) }
    LaunchedEffect(best) {
        if (!picked && region.isBlank() && best != null) region = best.code
    }

    var directLocal by rememberSaveable { mutableStateOf(true) }
    var blockAds by rememberSaveable { mutableStateOf(true) }
    var blockQuic by rememberSaveable { mutableStateOf(true) }
    var directTorrent by rememberSaveable { mutableStateOf(true) }
    var proxyAll by rememberSaveable { mutableStateOf(false) }
    var applyRules by rememberSaveable { mutableStateOf(!replay) }

    val palette by ThemeManager.palette.collectAsState()
    val amoled by ThemeManager.amoled.collectAsState()
    val dynamicColor by ThemeManager.dynamicColorEnabled.collectAsState()
    val connectStyle by remember { com.v2ray.ang.ui.bento.BentoPreferences.connectStyleFlow() }.collectAsState()
    val design by ThemeManager.design.collectAsState()
    val options = SetupRouting.Options(directLocal, blockAds, blockQuic, directTorrent, proxyAll)
    val preview = remember(region, options) { SetupRouting.forRegion(region, options) }

    fun finish(commit: Boolean) {
        if (commit) {
            if (region.isNotBlank()) SetupPreferences.setRegionCode(region)
            if (applyRules) SetupRouting.apply(region, options)
        } else if (region.isNotBlank() && SetupPreferences.regionCode().isBlank()) {
            SetupPreferences.setRegionCode(region)
        }
        SetupPreferences.setDone(true)
        onFinished()
    }

    fun onLanguage(code: String) {
        if (language == code) return
        language = code
        AppLocaleManager.setApplicationLanguage(code)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.ground)
            .systemBarsPadding()
            .padding(top = 12.dp, bottom = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepTrail(step, LAST_STEP + 1, Modifier.weight(1f))
            if (step < LAST_STEP) {
                Text(
                    stringResource(R.string.setup_skip),
                    style = MaterialTheme.typography.labelLarge,
                    color = c.muted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button) { finish(commit = false) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally { w -> if (forward) w / 5 else -w / 5 } + fadeIn()) togetherWith
                    (slideOutHorizontally { w -> if (forward) -w / 5 else w / 5 } + fadeOut())
            },
            label = "setup-step",
            modifier = Modifier.weight(1f),
        ) { current ->
            when (current) {
                0 -> WelcomeStep(language) { onLanguage(it) }
                1 -> RegionStep(
                    region = region,
                    detectedBy = if (picked) null else guesses.firstOrNull { it.code == region }?.source,
                    guesses = guesses,
                ) {
                    region = it
                    picked = true
                }
                2 -> RulesStep(
                    region = region,
                    preview = preview,
                    replay = replay,
                    applyRules = applyRules,
                    onApplyRules = { applyRules = it },
                    directLocal = directLocal,
                    onDirectLocal = { directLocal = it },
                    blockAds = blockAds,
                    onBlockAds = { blockAds = it },
                    blockQuic = blockQuic,
                    onBlockQuic = { blockQuic = it },
                    directTorrent = directTorrent,
                    onDirectTorrent = { directTorrent = it },
                    proxyAll = proxyAll,
                    onProxyAll = { proxyAll = it },
                )
                3 -> LookStep(
                    palette = palette,
                    amoled = amoled,
                    dynamicColor = dynamicColor,
                    connectStyle = connectStyle,
                    design = design,
                    onPalette = { ThemeManager.setPalette(it) },
                    onAmoled = { ThemeManager.setAmoled(it) },
                    onDynamic = { ThemeManager.setDynamicColorEnabled(it) },
                    onConnectStyle = { com.v2ray.ang.ui.bento.BentoPreferences.saveConnectStyle(it) },
                    onDesign = { ThemeManager.setDesign(it) },
                )
                else -> ReadyStep(region, applyRules, preview.size)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (step > 0) {
                FlowButton(stringResource(R.string.setup_back), primary = false) { step-- }
            }
            Spacer(Modifier.weight(1f))
            if (step == LAST_STEP) {
                FlowButton(stringResource(R.string.setup_finish), primary = true) { finish(commit = true) }
            } else {
                FlowButton(
                    stringResource(R.string.setup_next),
                    primary = true,
                    enabled = step != 1 || region.isNotBlank(),
                ) { step++ }
            }
        }
    }
}

private fun sourceOrder(source: String): Int = when (source) {
    "sim" -> 0
    "mobile" -> 1
    "network" -> 2
    else -> 3
}

@Composable
private fun StepTrail(current: Int, total: Int, modifier: Modifier = Modifier) {
    val c = Bento.colors
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { i ->
            val width by animateDpAsState(
                if (i == current) 34.dp else 10.dp,
                spring(dampingRatio = 0.6f, stiffness = 300f),
                label = "setup-trail-width",
            )
            val color by animateColorAsState(if (i <= current) c.lime else c.surface2, label = "setup-trail-color")
            Box(
                Modifier
                    .height(10.dp)
                    .width(width)
                    .clip(RoundedCornerShape(5.dp))
                    .background(color),
            )
        }
    }
}

@Composable
private fun FlowButton(label: String, primary: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val c = Bento.colors
    val container by animateColorAsState(
        when {
            !enabled -> c.surface2
            primary -> c.lime
            else -> c.surface
        },
        label = "setup-button-bg",
    )
    Box(
        Modifier
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(container)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 26.dp, vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            color = when {
                !enabled -> c.muted
                primary -> c.onLime
                else -> c.ink
            },
        )
    }
}

@Composable
private fun StepTitle(title: String, body: String) {
    val c = Bento.colors
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = c.ink)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            color = c.muted,
        )
    }
}

@Composable
private fun ChoiceTile(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Bento.colors
    val container by animateColorAsState(if (selected) c.lime else c.surface, label = "setup-choice-bg")
    val content by animateColorAsState(if (selected) c.onLime else c.ink, label = "setup-choice-fg")
    Box(
        modifier
            .heightIn(min = 54.dp)
            .clip(BentoShapes.small())
            .background(container)
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WelcomeStep(language: String, onLanguage: (String) -> Unit) {
    val c = Bento.colors
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BentoCard(
            tone = c.stageTone,
            shape = BentoShapes.card(),
            contentPadding = PaddingValues(22.dp),
        ) {
            Box(
                Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.lime),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_brand_mark_24dp),
                    contentDescription = null,
                    tint = c.onLime,
                    modifier = Modifier.size(40.dp),
                )
            }
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = c.onStage,
            )
            Text(
                stringResource(R.string.setup_welcome_body),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = c.onStage.copy(alpha = 0.88f),
            )
        }
        Text(
            stringResource(R.string.title_language),
            style = MaterialTheme.typography.labelLarge,
            color = c.muted,
            modifier = Modifier.padding(top = 4.dp),
        )
        val langs = com.v2ray.ang.enums.Language.entries.filter { it.code != "auto" }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in langs.chunked(2)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { lang ->
                        ChoiceTile(
                            label = lang.nativeName,
                            selected = language == lang.code,
                            modifier = Modifier.weight(1f),
                        ) { onLanguage(lang.code) }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        ChoiceTile(
            label = stringResource(R.string.settings_language_system),
            selected = language == "auto",
            modifier = Modifier.fillMaxWidth(),
        ) { onLanguage("auto") }
        val selectedLang = com.v2ray.ang.enums.Language.fromCode(language)
        if (selectedLang.code != "auto" && selectedLang.nativeName != stringResource(R.string.settings_language_system)) {
            // Keep the chosen language readable above the fold after activity recreation.
            Text("", modifier = Modifier.height(0.dp))
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun RegionStep(
    region: String,
    detectedBy: String?,
    guesses: List<RegionGuess>,
    onPick: (String) -> Unit,
) {
    val c = Bento.colors
    var query by rememberSaveable { mutableStateOf("") }
    val all = remember { RegionNames.codes() }
    val needle = query.trim().lowercase()
    val shown = remember(all, needle) {
        if (needle.isEmpty()) all.take(400).map { it to RegionNames.name(it) }
        else all.map { it to RegionNames.name(it) }
            .filter { (code, name) -> name.lowercase().contains(needle) || code.lowercase() == needle }
    }
    Column(Modifier.fillMaxSize()) {
        StepTitle(stringResource(R.string.setup_region_title), stringResource(R.string.setup_region_body))
        Spacer(Modifier.height(12.dp))
        if (region.isBlank()) {
            Text(
                stringResource(R.string.setup_region_needed),
                style = MaterialTheme.typography.bodyMedium,
                color = c.lime,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        } else {
            BentoCard(
                tone = c.stageTone,
                modifier = Modifier.padding(horizontal = 20.dp),
                shape = BentoShapes.small(),
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(RegionNames.flag(region), fontSize = 34.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            detectedBy?.let { stringResource(R.string.setup_region_detected, regionSourceLabel(it)) }
                                ?: stringResource(R.string.setup_region_picked),
                            style = MaterialTheme.typography.labelSmall,
                            color = c.onStage.copy(alpha = 0.8f),
                        )
                        Text(
                            RegionNames.name(region),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = c.onStage,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BentoPill(region, c.lime, c.onLime, numeric = true)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val others = guesses.distinctBy { it.code }.filter { it.code != region }
        if (others.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                others.forEach { guess ->
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.surface)
                            .clickable(role = Role.Button) { onPick(guess.code) }
                            .padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(RegionNames.flag(guess.code), fontSize = 20.sp)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                RegionNames.name(guess.code),
                                style = MaterialTheme.typography.labelLarge,
                                color = c.ink,
                                maxLines = 1,
                            )
                            Text(
                                regionSourceLabel(guess.source),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.muted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        SetupSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.setup_region_search),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(shown, key = { it.first }) { (code, name) ->
                val active = code == region
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(BentoShapes.small())
                        .background(if (active) c.selected else c.surface)
                        .semantics { selected = active }
                        .clickable(role = Role.RadioButton) { onPick(code) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(RegionNames.flag(code), fontSize = 20.sp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.ink,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(code, style = MaterialTheme.typography.labelMedium, color = c.muted)
                }
            }
        }
    }
}

@Composable
private fun SetupSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    Box(
        modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(c.surface)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = c.muted)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink),
            cursorBrush = SolidColor(c.lime),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun regionSourceLabel(source: String): String = stringResource(
    when (source) {
        "sim" -> R.string.setup_region_from_sim
        "mobile" -> R.string.setup_region_from_mobile
        "network" -> R.string.setup_region_from_network
        else -> R.string.setup_region_from_language
    },
)

@Composable
private fun RulesStep(
    region: String,
    preview: List<com.v2ray.ang.dto.entities.RulesetItem>,
    replay: Boolean,
    applyRules: Boolean,
    onApplyRules: (Boolean) -> Unit,
    directLocal: Boolean,
    onDirectLocal: (Boolean) -> Unit,
    blockAds: Boolean,
    onBlockAds: (Boolean) -> Unit,
    blockQuic: Boolean,
    onBlockQuic: (Boolean) -> Unit,
    directTorrent: Boolean,
    onDirectTorrent: (Boolean) -> Unit,
    proxyAll: Boolean,
    onProxyAll: (Boolean) -> Unit,
) {
    val c = Bento.colors
    val country = if (region.isBlank()) "" else RegionNames.name(region)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StepTitle(stringResource(R.string.setup_rules_title), stringResource(R.string.setup_rules_body))
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (replay) {
                SetupSwitchRow(
                    title = stringResource(R.string.setup_rules_apply),
                    summary = stringResource(R.string.setup_rules_apply_sum),
                    checked = applyRules,
                    enabled = true,
                    onChange = onApplyRules,
                )
            }
            val live = applyRules
            SetupSwitchRow(
                title = stringResource(R.string.setup_rules_proxy_all),
                summary = stringResource(R.string.setup_rules_proxy_all_sum),
                checked = proxyAll,
                enabled = live,
                onChange = onProxyAll,
            )
            if (region.isNotBlank()) {
                SetupSwitchRow(
                    title = stringResource(R.string.setup_rules_local, country),
                    summary = stringResource(R.string.setup_rules_local_sum),
                    checked = directLocal && !proxyAll,
                    enabled = live && !proxyAll,
                    onChange = onDirectLocal,
                    flag = region,
                )
            }
            SetupSwitchRow(
                title = stringResource(R.string.setup_rules_ads),
                summary = stringResource(R.string.setup_rules_ads_sum),
                checked = blockAds,
                enabled = live,
                onChange = onBlockAds,
            )
            SetupSwitchRow(
                title = stringResource(R.string.setup_rules_quic),
                summary = stringResource(R.string.setup_rules_quic_sum),
                checked = blockQuic,
                enabled = live,
                onChange = onBlockQuic,
            )
            SetupSwitchRow(
                title = stringResource(R.string.setup_rules_torrent),
                summary = stringResource(R.string.setup_rules_torrent_sum),
                checked = directTorrent && !proxyAll,
                enabled = live && !proxyAll,
                onChange = onDirectTorrent,
            )
            if (live) {
                BentoCard(
                    tone = c.surfaceTone,
                    shape = BentoShapes.small(),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Text(
                        stringResource(R.string.setup_rules_preview, preview.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.muted,
                    )
                    preview.forEach { rule ->
                        val (bg, fg) = when (rule.outboundTag) {
                            "block" -> c.pink.container to c.pink.content
                            "direct" -> c.cyan.container to c.cyan.content
                            else -> c.violet.container to c.violet.content
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BentoPill(rule.remarks.orEmpty(), bg, fg)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SetupSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
    flag: String? = null,
) {
    val c = Bento.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(BentoShapes.small())
            .background(c.surface)
            .clickable(enabled = enabled, role = Role.Switch) { onChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (flag != null) {
            Text(RegionNames.flag(flag), fontSize = 24.sp)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) c.ink else c.muted,
            )
            Text(summary, style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = c.lime, checkedThumbColor = c.onLime),
        )
    }
}

@Composable
fun PaletteLabel(id: String): String = stringResource(
    when (id) {
        "brand" -> R.string.palette_brand
        "accent" -> R.string.palette_accent
        "pastel" -> R.string.palette_pastel
        "vivid" -> R.string.palette_vivid
        "mono" -> R.string.palette_mono
        "citrus" -> R.string.palette_citrus
        "matcha" -> R.string.palette_matcha
        "neon" -> R.string.palette_neon
        "pistachio" -> R.string.palette_pistachio
        "ocean" -> R.string.palette_ocean
        "sunset" -> R.string.palette_sunset
        "berry" -> R.string.palette_berry
        else -> R.string.palette_emerald
    },
)

@Composable
fun PaletteSwatch(
    id: String,
    dark: Boolean,
    seed: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = remember(id, dark) { ZedBentoPalettes.of(id, dark, seed, amoled = false) }
    val ring = Bento.colors.lime
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .width(86.dp)
            .clip(shape)
            .then(if (selected) Modifier.border(2.dp, ring, shape) else Modifier)
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(colors.ground)
                .padding(5.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.weight(1f).height(22.dp).clip(RoundedCornerShape(7.dp)).background(colors.stage))
                    Box(Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(colors.lime))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    listOf(colors.cyan.container, colors.pink.container, colors.blue.container).forEach { tone ->
                        Box(Modifier.weight(1f).height(20.dp).clip(RoundedCornerShape(6.dp)).background(tone))
                    }
                }
            }
        }
        Text(
            PaletteLabel(id),
            style = MaterialTheme.typography.labelSmall,
            color = Bento.colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LookStep(
    palette: String,
    amoled: Boolean,
    dynamicColor: Boolean,
    connectStyle: String,
    design: String,
    onPalette: (String) -> Unit,
    onAmoled: (Boolean) -> Unit,
    onDynamic: (Boolean) -> Unit,
    onConnectStyle: (String) -> Unit,
    onDesign: (String) -> Unit,
) {
    val c = Bento.colors
    var themeMode by remember { mutableStateOf(ThemeManager.themeMode.value) }
    val dark = when (themeMode) {
        "1" -> false
        "2" -> true
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StepTitle(stringResource(R.string.setup_look_title), stringResource(R.string.setup_look_body))
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.design_title),
                style = MaterialTheme.typography.labelLarge,
                color = c.muted,
            )
            com.v2ray.ang.ui.bento.BentoDesigns.DESIGNS.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { id ->
                        ChoiceTile(
                            label = designLabel(id),
                            selected = design == id,
                            modifier = Modifier.weight(1f),
                        ) { onDesign(id) }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Text(
                stringResource(R.string.setup_theme_title),
                style = MaterialTheme.typography.labelLarge,
                color = c.muted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "0" to stringResource(R.string.setup_theme_system),
                    "1" to stringResource(R.string.setup_theme_light),
                    "2" to stringResource(R.string.setup_theme_dark),
                ).forEach { (mode, label) ->
                    ChoiceTile(label, themeMode == mode, Modifier.weight(1f)) {
                        themeMode = mode
                        ThemeManager.setThemeMode(mode)
                    }
                }
            }
            SetupSwitchRow(
                title = stringResource(R.string.title_pref_dynamic_color),
                summary = stringResource(R.string.summary_pref_dynamic_color),
                checked = dynamicColor,
                enabled = dynamicSupported,
                onChange = onDynamic,
            )
            SetupSwitchRow(
                title = stringResource(R.string.setup_amoled_title),
                summary = stringResource(R.string.setup_amoled_sum),
                checked = amoled,
                enabled = dark,
                onChange = onAmoled,
            )
            Text(
                stringResource(R.string.setup_palette_title),
                style = MaterialTheme.typography.labelLarge,
                color = c.muted,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(ZedBentoPalettes.IDS, key = { it }) { id ->
                PaletteSwatch(id, dark, Color(0xFF7C5CFF), palette == id) { onPalette(id) }
            }
        }
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.connect_styles_title),
                style = MaterialTheme.typography.labelLarge,
                color = c.muted,
                modifier = Modifier.padding(top = 2.dp),
            )
            com.v2ray.ang.ui.bento.BentoPreferences.CONNECT_STYLES.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { style ->
                        ChoiceTile(
                            label = connectStyleLabel(style),
                            selected = connectStyle == style,
                            modifier = Modifier.weight(1f),
                        ) { onConnectStyle(style) }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun designLabel(id: String): String = stringResource(
    when (id) {
        "pixel" -> R.string.design_pixel
        "classic" -> R.string.design_classic
        "glass" -> R.string.design_glass
        "noir" -> R.string.design_noir
        else -> R.string.design_bento
    },
)

@Composable
private fun connectStyleLabel(style: String): String = stringResource(
    when (style) {
        "morph" -> R.string.connect_style_morph
        "button" -> R.string.connect_style_button
        "rail" -> R.string.connect_style_rail
        "hold" -> R.string.connect_style_hold
        "tile" -> R.string.connect_style_tile
        else -> R.string.connect_style_slide
    },
)

@Composable
private fun ReadyStep(region: String, applyRules: Boolean, rules: Int) {
    val c = Bento.colors
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BentoCard(tone = c.limeTone, shape = BentoShapes.card(), contentPadding = PaddingValues(22.dp)) {
            BentoBadge(
                iconRes = R.drawable.ic_fab_check,
                container = c.onLime,
                content = c.lime,
                size = 58.dp,
                shape = RoundedCornerShape(18.dp),
            )
            Text(
                stringResource(R.string.setup_ready_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = c.onLime,
            )
            Text(
                stringResource(R.string.setup_ready_body),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = c.onLime.copy(alpha = 0.85f),
            )
        }
        if (region.isNotBlank()) {
            BentoCard(tone = c.surfaceTone, shape = BentoShapes.small(), contentPadding = PaddingValues(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(RegionNames.flag(region), fontSize = 30.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            RegionNames.name(region),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.ink,
                        )
                        Text(
                            if (applyRules) stringResource(R.string.setup_ready_rules, rules)
                            else stringResource(R.string.setup_ready_kept),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                }
            }
        }
        Text(
            stringResource(R.string.setup_ready_note),
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
    }
}

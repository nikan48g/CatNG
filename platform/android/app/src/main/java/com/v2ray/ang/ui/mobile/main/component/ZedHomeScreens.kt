package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.core.ConnectionStats
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.extension.toSpeedString
import com.v2ray.ang.extension.toTrafficString
import com.v2ray.ang.ui.bento.Bento
import com.v2ray.ang.ui.bento.BentoCard
import com.v2ray.ang.ui.bento.BentoPick
import com.v2ray.ang.ui.bento.BentoShapes
import com.v2ray.ang.ui.bento.BentoTone
import com.v2ray.ang.ui.bento.ZedDesignKit
import com.v2ray.ang.ui.bento.coreLabel
import com.v2ray.ang.ui.bento.coreSceneFor
import com.v2ray.ang.ui.bento.formatSessionTime
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.ui.mobile.main.MainUiState

@Composable
private fun statusLabel(uiState: MainUiState): String = when (uiState.status) {
    MainStatus.Connected -> stringResource(R.string.bento_status_connected)
    is MainStatus.Connecting -> stringResource(R.string.bento_status_connecting)
    is MainStatus.Testing, is MainStatus.TestProgress -> stringResource(R.string.bento_status_testing)
    else -> if (uiState.isRunning) stringResource(R.string.bento_status_connected) else stringResource(R.string.bento_status_disconnected)
}

@Composable
private fun serverName(activeProfile: ProfileItem?): String =
    activeProfile?.remarks?.takeIf { it.isNotBlank() } ?: stringResource(R.string.bento_no_server)

@Composable
private fun serverDetail(activeProfile: ProfileItem?): String =
    if (activeProfile == null) stringResource(R.string.bento_no_server_hint)
    else serverProtocolDescription(activeProfile)

private fun statusDotColor(uiState: MainUiState, default: Color): Color = when (uiState.status) {
    MainStatus.Connected -> Color(0xFF30D158)
    is MainStatus.Connecting, is MainStatus.Testing, is MainStatus.TestProgress -> Color(0xFFFFCC00)
    else -> default
}

// ---------------------------------------------------------------------------
// Liquid Glass home (ZedSecure's Glass layout)
// ---------------------------------------------------------------------------

@Composable
fun GlassHomeScreen(
    uiState: MainUiState,
    activeProfile: ProfileItem?,
    stats: ConnectionStats,
    picks: List<BentoPick>,
    onSelectServer: (String) -> Unit,
    onTestCurrent: () -> Unit,
    onOpenConfigs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .verticalScrollbar(scrollState)
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Large-title glass module with the active server.
        BentoCard(
            tone = c.stageTone,
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenConfigs),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(c.lime),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_brand_mark_24dp),
                        contentDescription = null,
                        tint = c.onLime,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        coreLabel(coreSceneFor(activeProfile)).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = c.muted,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        serverName(activeProfile),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        serverDetail(activeProfile),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(c.lime)
                        .clickable(onClick = onTestCurrent)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusDotColor(uiState, c.onLime.copy(alpha = 0.5f))),
                    )
                    Text(
                        stringResource(R.string.bento_tap_test),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.onLime,
                    )
                }
            }
        }

        GlassMetricGrid(stats, uiState)

        if (picks.isNotEmpty()) {
            Text(
                stringResource(R.string.bento_fastest),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = c.muted,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
            picks.forEachIndexed { index, pick ->
                BentoCard(
                    tone = c.surfaceTone,
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectServer(pick.guid) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                pick.remarks,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = c.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (pick.detail.isNotBlank()) {
                                Text(
                                    pick.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            "${pick.pingMs} ms",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = c.lime,
                        )
                    }
                }
            }
        } else if (activeProfile == null) {
            BentoCard(
                tone = c.surfaceTone,
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenConfigs),
            ) {
                Text(
                    stringResource(R.string.bento_no_server_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted,
                )
            }
        }
    }
}

@Composable
private fun GlassMetricGrid(stats: ConnectionStats, uiState: MainUiState) {
    val c = Bento.colors
    val cells = listOf(
        stringResource(R.string.bento_session) to formatSessionTime(stats.sessionSeconds),
        stringResource(R.string.bento_total_traffic) to stats.totalBytes.toTrafficString(),
        stringResource(R.string.bento_download) to (stats.downloadBps.toSpeedString() + "/s"),
        stringResource(R.string.bento_upload) to (stats.uploadBps.toSpeedString() + "/s"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        cells.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (label, value) ->
                    BentoCard(
                        tone = c.surfaceTone,
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = c.muted)
                        Text(
                            value,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        // Status strip as a narrow glass capsule.
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(c.surface)
                .border(1.dp, c.line, RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(statusDotColor(uiState, c.muted)),
            )
            Text(
                statusLabel(uiState),
                style = MaterialTheme.typography.labelLarge,
                color = c.ink,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (uiState.isRunning) formatSessionTime(stats.sessionSeconds) else "",
                style = MaterialTheme.typography.labelMedium,
                color = c.muted,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Noir home (ZedSecure's Noir layout)
// ---------------------------------------------------------------------------

@Composable
fun NoirHomeScreen(
    uiState: MainUiState,
    activeProfile: ProfileItem?,
    stats: ConnectionStats,
    picks: List<BentoPick>,
    onSelectServer: (String) -> Unit,
    onTestCurrent: () -> Unit,
    onOpenConfigs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    val scrollState = rememberScrollState()
    val mono = FontFamily.Monospace
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .verticalScrollbar(scrollState)
            .padding(horizontal = 18.dp)
            .padding(top = 8.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusDotColor(uiState, c.muted)),
            )
            Text(
                stringResource(R.string.bento_current_server).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = c.muted,
                letterSpacing = 2.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                coreLabel(coreSceneFor(activeProfile)),
                style = MaterialTheme.typography.labelSmall,
                color = c.lime,
                fontFamily = mono,
            )
        }
        Text(
            serverName(activeProfile),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 40.sp,
            color = c.ink,
            modifier = Modifier.clickable(onClick = onOpenConfigs),
        )
        Text(
            serverDetail(activeProfile),
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.lime)
                    .clickable(onClick = onTestCurrent)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    stringResource(R.string.bento_tap_test).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = c.onLime,
                    letterSpacing = 0.8.sp,
                )
            }
            Text(
                statusLabel(uiState).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = c.muted,
                letterSpacing = 1.4.sp,
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
        NoirStatRow(stringResource(R.string.bento_session), formatSessionTime(stats.sessionSeconds), mono)
        NoirStatRow(stringResource(R.string.bento_total_traffic), stats.totalBytes.toTrafficString(), mono)
        NoirStatRow(stringResource(R.string.bento_download), stats.downloadBps.toSpeedString() + "/s", mono)
        NoirStatRow(stringResource(R.string.bento_upload), stats.uploadBps.toSpeedString() + "/s", mono)
        if (picks.isNotEmpty()) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
            Text(
                stringResource(R.string.bento_fastest).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = c.muted,
                letterSpacing = 1.6.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
            picks.forEach { pick ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onSelectServer(pick.guid) }
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            pick.remarks,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${pick.pingMs}ms",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = mono,
                            color = c.lime,
                        )
                    }
                    if (pick.detail.isNotBlank()) {
                        Text(
                            pick.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
            }
        }
    }
}

@Composable
private fun NoirStatRow(label: String, value: String, mono: FontFamily) {
    val c = Bento.colors
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = c.muted,
            letterSpacing = 1.3.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            fontFamily = mono,
            color = c.ink,
        )
    }
}

// ---------------------------------------------------------------------------
// Pixel home (Material 3 Expressive layout)
// ---------------------------------------------------------------------------

@Composable
fun PixelHomeScreen(
    uiState: MainUiState,
    activeProfile: ProfileItem?,
    stats: ConnectionStats,
    picks: List<BentoPick>,
    onSelectServer: (String) -> Unit,
    onTestCurrent: () -> Unit,
    onOpenConfigs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .verticalScrollbar(scrollState)
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BentoCard(
            tone = c.limeTone,
            shape = RoundedCornerShape(32.dp),
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenConfigs),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.onLime.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_brand_mark_24dp),
                        contentDescription = null,
                        tint = c.onLime,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        serverName(activeProfile),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = c.onLime,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        serverDetail(activeProfile),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onLime.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    painterResource(R.drawable.ic_stop_24dp),
                    contentDescription = null,
                    tint = c.onLime.copy(alpha = 0.75f),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PixelStatCell(
                label = stringResource(R.string.bento_session),
                value = formatSessionTime(stats.sessionSeconds),
                modifier = Modifier.weight(1f),
                onClick = onTestCurrent,
            )
            PixelStatCell(
                label = stringResource(R.string.bento_total_traffic),
                value = stats.totalBytes.toTrafficString(),
                modifier = Modifier.weight(1f),
                onClick = onTestCurrent,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PixelStatCell(
                label = stringResource(R.string.bento_download),
                value = stats.downloadBps.toSpeedString() + "/s",
                modifier = Modifier.weight(1f),
            )
            PixelStatCell(
                label = stringResource(R.string.bento_upload),
                value = stats.uploadBps.toSpeedString() + "/s",
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            statusLabel(uiState),
            style = MaterialTheme.typography.labelLarge,
            color = c.muted,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
        if (picks.isNotEmpty()) {
            Text(
                stringResource(R.string.bento_fastest),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = c.muted,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
            picks.forEach { pick ->
                BentoCard(
                    tone = c.surfaceTone,
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onSelectServer(pick.guid) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                pick.remarks,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = c.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (pick.detail.isNotBlank()) {
                                Text(
                                    pick.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            "${pick.pingMs} ms",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.lime,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PixelStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val c = Bento.colors
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier
            .clip(shape)
            .background(c.surface)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = c.muted)
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------------------
// Classic home (ZedSecure's Old / classic Material layout)
// ---------------------------------------------------------------------------

@Composable
fun ClassicHomeScreen(
    uiState: MainUiState,
    activeProfile: ProfileItem?,
    stats: ConnectionStats,
    picks: List<BentoPick>,
    onSelectServer: (String) -> Unit,
    onTestCurrent: () -> Unit,
    onOpenConfigs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .verticalScrollbar(scrollState)
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.surface)
                .border(1.dp, c.line, RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenConfigs)
                .padding(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.bento_current_server),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.muted,
                )
                Text(
                    serverName(activeProfile),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    serverDetail(activeProfile),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusDotColor(uiState, c.muted)),
                    )
                    Text(statusLabel(uiState), style = MaterialTheme.typography.labelMedium, color = c.ink)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ClassicAction(
                label = stringResource(R.string.bento_tap_test),
                onClick = onTestCurrent,
                modifier = Modifier.weight(1f),
                primary = true,
            )
            ClassicAction(
                label = stringResource(R.string.title_server),
                onClick = onOpenConfigs,
                modifier = Modifier.weight(1f),
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.surface)
                .border(1.dp, c.line, RoundedCornerShape(14.dp)),
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                ClassicRow(stringResource(R.string.bento_session), formatSessionTime(stats.sessionSeconds))
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                ClassicRow(stringResource(R.string.bento_total_traffic), stats.totalBytes.toTrafficString())
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                ClassicRow(stringResource(R.string.bento_download), stats.downloadBps.toSpeedString() + "/s")
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                ClassicRow(stringResource(R.string.bento_upload), stats.uploadBps.toSpeedString() + "/s")
            }
        }
        if (picks.isNotEmpty()) {
            Text(
                stringResource(R.string.bento_fastest),
                style = MaterialTheme.typography.labelLarge,
                color = c.muted,
                modifier = Modifier.padding(start = 2.dp, top = 4.dp),
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surface)
                    .border(1.dp, c.line, RoundedCornerShape(14.dp)),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    picks.forEachIndexed { index, pick ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSelectServer(pick.guid) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    pick.remarks,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (pick.detail.isNotBlank()) {
                                    Text(
                                        pick.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Text(
                                "${pick.pingMs} ms",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.lime,
                            )
                        }
                        if (index != picks.lastIndex) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassicAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
) {
    val c = Bento.colors
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (primary) c.lime else c.surface)
            .then(if (primary) Modifier else Modifier.border(1.dp, c.line, RoundedCornerShape(12.dp)))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) c.onLime else c.ink,
        )
    }
}

@Composable
private fun ClassicRow(label: String, value: String) {
    val c = Bento.colors
    Row(
        Modifier.fillMaxWidth().padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = c.ink)
    }
}

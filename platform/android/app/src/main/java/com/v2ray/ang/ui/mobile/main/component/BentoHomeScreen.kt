package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.core.ConnectionStats
import com.v2ray.ang.dto.ConnectionTestResult
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.extension.toSpeedString
import com.v2ray.ang.extension.toTrafficString
import com.v2ray.ang.ui.bento.Bento
import com.v2ray.ang.ui.bento.BentoCard
import com.v2ray.ang.ui.bento.BentoMetrics
import com.v2ray.ang.ui.bento.BentoPick
import com.v2ray.ang.ui.bento.BentoPill
import com.v2ray.ang.ui.bento.BentoSectionTitle
import com.v2ray.ang.ui.bento.BentoShapes
import com.v2ray.ang.ui.bento.coreLabel
import com.v2ray.ang.ui.bento.coreSceneFor
import com.v2ray.ang.ui.bento.formatSessionTime
import com.v2ray.ang.ui.bento.homeSceneState
import com.v2ray.ang.ui.bento.scenes.CoreSceneHost
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.ui.mobile.main.MainUiState
import com.v2ray.ang.ui.mobile.main.component.serverProtocolDescription

@Composable
fun BentoHomeScreen(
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
    val downloadHistory = remember { mutableStateListOf<Long>() }
    val uploadHistory = remember { mutableStateListOf<Long>() }

    LaunchedEffect(stats) {
        if (stats == ConnectionStats()) {
            downloadHistory.clear()
            uploadHistory.clear()
        } else {
            downloadHistory.add(stats.downloadBps)
            if (downloadHistory.size > HISTORY_SIZE) downloadHistory.removeAt(0)
            uploadHistory.add(stats.uploadBps)
            if (uploadHistory.size > HISTORY_SIZE) uploadHistory.removeAt(0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .verticalScrollbar(scrollState)
            .padding(horizontal = BentoMetrics.gutter)
            .padding(top = 6.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(BentoMetrics.gap),
    ) {
        HomeHeroCard(
            activeProfile = activeProfile,
            isRunning = uiState.isRunning,
            status = uiState.status,
            onTestCurrent = onTestCurrent,
            onOpenConfigs = onOpenConfigs,
        )

        val stripTone = statusStripTone(uiState.status)
        if (stripTone != null) {
            BentoCard(
                tone = stripTone,
                shape = BentoShapes.small(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val dotColor = when (uiState.status) {
                        is MainStatus.Connecting, MainStatus.Testing, is MainStatus.TestProgress -> c.mid
                        is MainStatus.ConnectionTest ->
                            if (uiState.status.result.delayMillis < 0L) c.bad else c.good
                        else -> c.muted
                    }
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    Text(
                        text = bentoStatusText(uiState.status),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = stripTone.content,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BentoMetrics.gap),
        ) {
            HomeStatTile(
                label = stringResource(R.string.bento_session),
                value = formatSessionTime(stats.sessionSeconds),
                modifier = Modifier.weight(1f),
            )
            HomeStatTile(
                label = stringResource(R.string.bento_total_traffic),
                value = stats.totalBytes.toTrafficString(),
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BentoMetrics.gap),
        ) {
            HomeSpeedTile(
                label = stringResource(R.string.bento_download),
                value = stats.downloadBps.toSpeedString(),
                history = downloadHistory,
                lineColor = c.good,
                modifier = Modifier.weight(1f),
            )
            HomeSpeedTile(
                label = stringResource(R.string.bento_upload),
                value = stats.uploadBps.toSpeedString(),
                history = uploadHistory,
                lineColor = c.cyan.content,
                modifier = Modifier.weight(1f),
            )
        }

        if (picks.isNotEmpty()) {
            BentoSectionTitle(text = stringResource(R.string.bento_fastest))
            picks.forEachIndexed { index, pick ->
                FastestPickRow(
                    rank = index + 1,
                    pick = pick,
                    onClick = { onSelectServer(pick.guid) },
                )
            }
        }
    }
}

private const val HISTORY_SIZE = 24

@Composable
private fun HomeHeroCard(
    activeProfile: ProfileItem?,
    isRunning: Boolean,
    status: MainStatus,
    onTestCurrent: () -> Unit,
    onOpenConfigs: () -> Unit,
) {
    val c = Bento.colors
    val scene = coreSceneFor(activeProfile)
    val sceneState = homeSceneState(isRunning, status)
    val shape = BentoShapes.hero()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "home-hero-press",
    )
    val stateDot by animateColorAsState(
        targetValue = when (sceneState) {
            com.v2ray.ang.ui.bento.SceneState.Idle -> c.muted
            com.v2ray.ang.ui.bento.SceneState.Connecting -> c.mid
            com.v2ray.ang.ui.bento.SceneState.Connected -> c.goodOnStage
        },
        label = "home-hero-dot",
    )
    // Scenes are drawn light in the light theme; a dark scrim and pill background keep the
    // white stage copy readable on every core scene.
    val scrimAlpha = if (c.dark) 0f else 0.55f
    val chipBackground = if (c.dark) c.chipOnStage else Color.Black.copy(alpha = 0.35f)
    val detailAlpha = if (c.dark) 0.8f else 0.92f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(236.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(c.stage)
            .clickable(
                interactionSource = source,
                indication = ripple(color = c.onStage),
                role = Role.Button,
                onClick = onOpenConfigs,
            ),
    ) {
        CoreSceneHost(
            scene = scene,
            state = sceneState,
            modifier = Modifier.matchParentSize(),
        )
        if (scrimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = scrimAlpha)),
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.42f to Color.Transparent,
                        1f to c.stage.copy(alpha = 0.9f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BentoPill(
                    text = coreLabel(scene),
                    container = chipBackground,
                    content = c.onStage,
                    dot = stateDot,
                )
                Spacer(Modifier.weight(1f))
                if (activeProfile != null) {
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.bento_tap_test),
                                onClick = onTestCurrent,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        BentoPill(
                            text = heroPingText(status),
                            container = chipBackground,
                            content = c.onStage,
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            if (activeProfile == null) {
                Text(
                    text = stringResource(R.string.bento_no_server),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = c.onStage,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.bento_no_server_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onStage.copy(alpha = detailAlpha),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = activeProfile.remarks.ifBlank { stringResource(R.string.bento_current_server) },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = c.onStage,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = serverProtocolDescription(activeProfile),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onStage.copy(alpha = detailAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HomeStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    BentoCard(
        tone = c.surfaceTone,
        modifier = modifier,
        shape = BentoShapes.small(),
        contentPadding = PaddingValues(14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = c.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeSpeedTile(
    label: String,
    value: String,
    history: List<Long>,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    BentoCard(
        tone = c.surfaceTone,
        modifier = modifier,
        shape = BentoShapes.small(),
        contentPadding = PaddingValues(14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = c.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Sparkline(
            values = history,
            lineColor = lineColor,
            baselineColor = c.line,
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
        )
    }
}

@Composable
private fun Sparkline(
    values: List<Long>,
    lineColor: Color,
    baselineColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val bottom = size.height - 1.5f
        drawLine(
            color = baselineColor.copy(alpha = 0.45f),
            start = Offset(0f, bottom),
            end = Offset(size.width, bottom),
            strokeWidth = 1.5f,
        )
        if (values.isEmpty()) {
            drawLine(
                color = lineColor.copy(alpha = 0.45f),
                start = Offset(0f, bottom - 4f),
                end = Offset(size.width, bottom - 4f),
                strokeWidth = 2f,
                cap = StrokeCap.Round,
            )
            return@Canvas
        }
        val maxValue = values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        val usableHeight = (size.height - 6f).coerceAtLeast(1f)
        val step = if (values.size > 1) size.width / (values.size - 1) else 0f
        val path = Path()
        var lastX = 0f
        var lastY = bottom - 2f
        values.forEachIndexed { index, value ->
            val x = if (values.size > 1) index * step else size.width / 2f
            val y = bottom - 2f - (value.toFloat() / maxValue.toFloat()) * usableHeight
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            lastX = x
            lastY = y
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(color = lineColor, radius = 2.6f, center = Offset(lastX, lastY))
    }
}

@Composable
private fun FastestPickRow(
    rank: Int,
    pick: BentoPick,
    onClick: () -> Unit,
) {
    val c = Bento.colors
    BentoCard(
        tone = c.surfaceTone,
        shape = BentoShapes.small(),
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.selected),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = rank.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.lime,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pick.remarks.ifBlank { pick.guid },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (pick.detail.isNotBlank()) {
                    Text(
                        text = pick.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.pingColor(pick.pingMs.toInt()).copy(alpha = 0.16f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.server_test_delay_value, pick.pingMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = c.pingColor(pick.pingMs.toInt()),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun heroPingText(status: MainStatus): String = when (status) {
    is MainStatus.ConnectionTest ->
        if (status.result.delayMillis >= 0L) {
            stringResource(R.string.server_test_delay_value, status.result.delayMillis)
        } else {
            stringResource(R.string.bento_tap_test)
        }
    MainStatus.Testing, is MainStatus.TestProgress -> stringResource(R.string.bento_status_testing)
    else -> stringResource(R.string.bento_tap_test)
}

@Composable
private fun statusStripTone(status: MainStatus): com.v2ray.ang.ui.bento.BentoTone? {
    val c = Bento.colors
    return when (status) {
        is MainStatus.Connecting, MainStatus.Testing, is MainStatus.TestProgress -> c.surfaceTone
        is MainStatus.ConnectionTest ->
            if (status.result.delayMillis < 0L) c.coral else c.surfaceTone
        else -> null
    }
}

@Composable
internal fun bentoStatusLabel(isRunning: Boolean, status: MainStatus): String = when {
    !isRunning -> stringResource(R.string.bento_status_disconnected)
    status is MainStatus.Connecting -> stringResource(R.string.bento_status_connecting)
    status is MainStatus.Testing || status is MainStatus.TestProgress ->
        stringResource(R.string.bento_status_testing)
    else -> stringResource(R.string.bento_status_connected)
}

@Composable
internal fun bentoStatusDot(isRunning: Boolean, status: MainStatus): Color {
    val c = Bento.colors
    return when {
        !isRunning -> c.muted
        status is MainStatus.Connecting -> c.mid
        status is MainStatus.Testing || status is MainStatus.TestProgress -> c.mid
        else -> c.good
    }
}

@Composable
internal fun bentoStatusText(status: MainStatus): String = when (status) {
    MainStatus.Disconnected -> stringResource(R.string.connection_not_connected)
    MainStatus.Connected -> stringResource(R.string.connection_connected)
    is MainStatus.Connecting -> status.message
    MainStatus.Testing -> stringResource(R.string.connection_test_testing)
    is MainStatus.TestProgress -> stringResource(
        R.string.connection_running_task_left,
        status.progress,
    )
    is MainStatus.ConnectionTest -> bentoConnectionTestText(status.result)
}

@Composable
private fun bentoConnectionTestText(result: ConnectionTestResult): String {
    val summary = if (result.delayMillis >= 0L) {
        val delay = stringResource(R.string.server_test_delay_value, result.delayMillis)
        stringResource(R.string.connection_test_available, delay)
    } else {
        val detail = result.errorMessage.ifBlank {
            stringResource(R.string.connection_test_empty_message)
        }
        stringResource(R.string.connection_test_error, detail)
    }
    if (result.delayMillis < 0L || (result.country == null && result.ipAddress == null)) {
        return summary
    }
    val unknown = stringResource(R.string.value_unknown)
    return "$summary\n(${result.country ?: unknown}) ${result.ipAddress ?: unknown}"
}

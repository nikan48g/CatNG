package com.v2ray.ang.ui.bento

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.ui.mobile.main.MainStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The connect control on the Home screen. CatNG's classic slide bar is kept, and the styles from
 * ZedSecure's Bento connect picker are offered alongside it: Morph, Button, Rail, Hold and Tile.
 */
@Composable
fun BentoConnectBar(
    style: String,
    displayText: String,
    isRunning: Boolean,
    status: MainStatus,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (style) {
        "morph" -> ConnectMorph(displayText, isRunning, status, onToggle, modifier)
        "button" -> ConnectButton(displayText, isRunning, status, onToggle, modifier)
        "rail" -> ConnectRail(displayText, isRunning, status, onToggle, modifier)
        "hold" -> ConnectHold(displayText, isRunning, status, onToggle, modifier)
        "tile" -> ConnectTile(displayText, isRunning, status, onToggle, modifier)
        else -> BentoSlideToConnect(
            displayText = displayText,
            isRunning = isRunning,
            status = status,
            onToggle = onToggle,
            modifier = modifier,
        )
    }
}

private val ConnectConnecting = "connecting"

private fun connectHint(status: MainStatus, isRunning: Boolean, tap: Boolean): String = when {
    isRunning && status is MainStatus.Connecting -> ConnectConnecting
    isRunning -> if (tap) "tap_disconnect" else "hold_disconnect"
    !isRunning -> if (tap) "tap_connect" else "hold_connect"
    else -> "tap_connect"
}

@Composable
private fun hintText(key: String): String = when (key) {
    ConnectConnecting -> stringResource(R.string.bento_slide_connecting)
    "tap_disconnect" -> stringResource(R.string.connect_tap_disconnect)
    "tap_connect" -> stringResource(R.string.connect_tap_connect)
    "hold_disconnect" -> stringResource(R.string.connect_hold_disconnect)
    else -> stringResource(R.string.connect_hold_connect)
}

@Composable
private fun PowerCircle(
    engaged: Boolean,
    container: Color,
    content: Color,
    size: Int,
) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (engaged) R.drawable.ic_stop_24dp else R.drawable.ic_play_24dp),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size((size * 0.46f).dp),
        )
    }
}

@Composable
private fun ConnectMorph(
    displayText: String,
    isRunning: Boolean,
    status: MainStatus,
    onToggle: () -> Unit,
    modifier: Modifier,
) {
    val c = Bento.colors
    val haptics = LocalHapticFeedback.current
    val engaged = isRunning
    val container by animateColorAsState(if (engaged) c.stage else c.lime, label = "morph-container")
    val ink by animateColorAsState(if (engaged) c.onStage else c.onLime, label = "morph-ink")
    val source = remember { MutableInteractionSource() }
    val label = stringResource(if (engaged) R.string.acc_stop else R.string.acc_start)
    val hint = hintText(connectHint(status, isRunning, tap = true))
    Row(
        modifier
            .fillMaxWidth()
            .height(BentoSlideHeight)
            .clip(BentoShapes.block())
            .background(container)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                stateDescription = displayText
                onClick(label) { onToggle(); true }
            }
            .clickable(source, ripple(color = ink), role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PowerCircle(engaged, if (engaged) c.lime else c.onLime, if (engaged) c.onLime else c.lime, 56)
        Column(Modifier.weight(1f)) {
            Text(
                displayText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(hint, style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.72f), maxLines = 1)
        }
    }
}

@Composable
private fun ConnectButton(
    displayText: String,
    isRunning: Boolean,
    status: MainStatus,
    onToggle: () -> Unit,
    modifier: Modifier,
) {
    val c = Bento.colors
    val haptics = LocalHapticFeedback.current
    val engaged = isRunning
    val container by animateColorAsState(if (engaged) c.stage else c.lime, label = "button-container")
    val ink by animateColorAsState(if (engaged) c.onStage else c.onLime, label = "button-ink")
    val source = remember { MutableInteractionSource() }
    val hint = hintText(connectHint(status, isRunning, tap = true))
    Box(
        modifier
            .fillMaxWidth()
            .height(BentoSlideHeight)
            .clip(RoundedCornerShape(28.dp))
            .background(container)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                stateDescription = displayText
                onClick(hint) { onToggle(); true }
            }
            .clickable(source, ripple(color = ink), role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            }
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                painterResource(if (engaged) R.drawable.ic_stop_24dp else R.drawable.ic_play_24dp),
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(26.dp),
            )
            Column {
                Text(
                    if (engaged) stringResource(R.string.acc_stop) else stringResource(R.string.acc_start),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                )
                Text(hint, style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.72f), maxLines = 1)
            }
        }
    }
}

@Composable
private fun ConnectRail(
    displayText: String,
    isRunning: Boolean,
    status: MainStatus,
    onToggle: () -> Unit,
    modifier: Modifier,
) {
    val c = Bento.colors
    val haptics = LocalHapticFeedback.current
    val engaged = isRunning
    val knob by animateFloatAsState(if (engaged) 1f else 0f, tween(260), label = "rail-knob")
    val container by animateColorAsState(if (engaged) c.lime else c.surface, label = "rail-bg")
    val ink by animateColorAsState(if (engaged) c.onLime else c.ink, label = "rail-ink")
    val source = remember { MutableInteractionSource() }
    val hint = hintText(connectHint(status, isRunning, tap = true))
    Box(
        modifier
            .fillMaxWidth()
            .height(BentoSlideHeight)
            .clip(BentoShapes.block())
            .background(container)
            .then(if (engaged) Modifier else Modifier.border(1.dp, c.line, BentoShapes.block()))
            .semantics(mergeDescendants = true) {
                role = Role.Button
                stateDescription = displayText
                onClick(hint) { onToggle(); true }
            }
            .clickable(source, ripple(color = ink), role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            },
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PowerCircle(engaged, if (engaged) c.onLime else c.lime, if (engaged) c.lime else c.onLime, 56)
            Box(Modifier.weight(1f)) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        displayText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(hint, style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.7f), maxLines = 1)
                }
            }
            Box(
                Modifier
                    .width(54.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(if (engaged) c.onLime.copy(alpha = 0.24f) else c.lime.copy(alpha = 0.24f)),
            ) {
                Box(
                    Modifier
                        .align(if (engaged) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(horizontal = if (engaged) 3.dp else 3.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (engaged) c.onLime else c.lime),
                )
            }
        }
        // Subtle progress line under the label while the tunnel is coming up.
        if (isRunning && status is MainStatus.Connecting) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.35f + 0.45f * knob)
                    .height(3.dp)
                    .background(c.onLime.copy(alpha = 0.5f)),
            )
        }
    }
}

@Composable
private fun ConnectHold(
    displayText: String,
    isRunning: Boolean,
    status: MainStatus,
    onToggle: () -> Unit,
    modifier: Modifier,
) {
    val c = Bento.colors
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var holding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var holdJob by remember { mutableStateOf<Job?>(null) }
    val container by animateColorAsState(if (holding) c.stage else c.lime, label = "hold-container")
    val ink by animateColorAsState(if (holding) c.onStage else c.onLime, label = "hold-ink")
    val hint = hintText(connectHint(status, isRunning, tap = false))

    Box(
        modifier
            .fillMaxWidth()
            .height(BentoSlideHeight)
            .clip(BentoShapes.block())
            .background(container)
            .pointerInput(isRunning, status) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        progress = 0f
                        val job = scope.launch {
                            val steps = 20
                            repeat(steps) { i ->
                                delay(HOLD_MS / steps)
                                progress = (i + 1) / steps.toFloat()
                            }
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggle()
                        }
                        holdJob = job
                        tryAwaitRelease()
                        job.cancel()
                        holdJob = null
                        holding = false
                        progress = 0f
                    },
                )
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                stateDescription = displayText
                onClick(hint) { onToggle(); true }
            },
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PowerCircle(isRunning, if (isRunning) c.lime else c.onLime, if (isRunning) c.onLime else c.lime, 56)
            Column(Modifier.weight(1f)) {
                Text(
                    displayText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (holding) stringResource(R.string.connect_hold_hint) else hint,
                    style = MaterialTheme.typography.labelMedium,
                    color = ink.copy(alpha = 0.72f),
                    maxLines = 1,
                )
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(progress)
                .height(5.dp)
                .background(c.onLime),
        )
    }
}

@Composable
private fun ConnectTile(
    displayText: String,
    isRunning: Boolean,
    status: MainStatus,
    onToggle: () -> Unit,
    modifier: Modifier,
) {
    val c = Bento.colors
    val haptics = LocalHapticFeedback.current
    val engaged = isRunning
    val source = remember { MutableInteractionSource() }
    val hint = hintText(connectHint(status, isRunning, tap = true))
    Row(
        modifier
            .fillMaxWidth()
            .height(BentoSlideHeight)
            .clip(BentoShapes.card())
            .background(if (engaged) c.stage else c.surface)
            .then(if (engaged) Modifier else Modifier.border(1.dp, c.line, BentoShapes.card()))
            .semantics(mergeDescendants = true) {
                role = Role.Button
                stateDescription = displayText
                onClick(hint) { onToggle(); true }
            }
            .clickable(source, ripple(color = if (engaged) c.onStage else c.ink), role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .width(76.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(18.dp))
                .background(c.lime),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (engaged) R.drawable.ic_stop_24dp else R.drawable.ic_play_24dp),
                contentDescription = null,
                tint = c.onLime,
                modifier = Modifier.size(30.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                if (engaged) stringResource(R.string.acc_stop) else stringResource(R.string.acc_start),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (engaged) c.onStage else c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (engaged) displayText else hint,
                style = MaterialTheme.typography.labelMedium,
                color = (if (engaged) c.onStage else c.muted).copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val HOLD_MS = 650L

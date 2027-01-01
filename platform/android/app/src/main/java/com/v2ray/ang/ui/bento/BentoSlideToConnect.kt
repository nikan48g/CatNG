package com.v2ray.ang.ui.bento

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.ui.mobile.main.MainStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private const val THRESHOLD = 0.72f
private val WAVE_AMP = 4.5.dp
private val WAVE_LENGTH = 32.dp
val BentoSlideHeight: androidx.compose.ui.unit.Dp = 84.dp

@Composable
fun BentoSlideToConnect(
    displayText: String,
    isRunning: Boolean,
    status: MainStatus,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reduceMotion = Bento.reduceMotion
    val connecting = status is MainStatus.Connecting && isRunning
    val busy = isRunning && status is MainStatus.Connecting
    val engaged = isRunning
    val rest = if (engaged) 1f else 0f

    var position by remember { mutableFloatStateOf(rest) }
    var dragging by remember { mutableStateOf(false) }
    var toggleAttempt by remember { mutableIntStateOf(0) }
    var settle by remember { mutableStateOf<Job?>(null) }

    fun settleTo(target: Float) {
        settle?.cancel()
        settle = scope.launch {
            animate(
                initialValue = position,
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
            ) { value, _ -> position = value }
        }
    }

    // A failed toggle (no profile, cancelled VPN permission, ...) leaves rest unchanged; the
    // attempt counter still re-runs this effect so the knob springs back instead of sticking.
    LaunchedEffect(rest, toggleAttempt) {
        if (!dragging) settleTo(rest)
    }

    val title = if (connecting) stringResource(R.string.bento_slide_connecting) else displayText
    val hint = when {
        connecting -> stringResource(R.string.bento_slide_connecting)
        engaged -> stringResource(R.string.bento_slide_disconnect)
        else -> stringResource(R.string.bento_slide_connect)
    }
    val actionLabel = if (engaged) stringResource(R.string.acc_stop) else stringResource(R.string.acc_start)
    val dot by animateColorAsState(
        targetValue = when {
            connecting -> c.stage.copy(alpha = 0.65f)
            engaged -> c.stage
            else -> c.onLime.copy(alpha = 0.4f)
        },
        label = "connect-dot",
    )

    val wavePhase = if (busy && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "connect-wave")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "connect-wave-phase",
        ).value
    } else {
        0f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(BentoSlideHeight)
            .clip(BentoShapes.block())
            .background(c.lime)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                stateDescription = title
                onClick(actionLabel) {
                    onToggle()
                    true
                }
            }
            .padding(start = 14.dp, end = 14.dp, top = 9.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dot),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title.ifBlank { hint },
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                color = c.onLime,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                color = c.onLime.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(44.dp)) {
            val density = LocalDensity.current
            val knob = 40.dp
            val range = with(density) { (maxWidth - knob).toPx().coerceAtLeast(1f) }
            val draggableState = rememberDraggableState { delta ->
                if (!busy) {
                    position = (position + delta / range).coerceIn(0f, 1f)
                }
            }
            val knobAmp = with(density) { WAVE_AMP.toPx() }
            val knobWavelength = waveLength(range, with(density) { WAVE_LENGTH.toPx() })
            val path = remember { Path() }
            val tap: () -> Unit = {
                if (busy) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                } else {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onToggle()
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(busy) {
                        detectTapGestures(onTap = { tap() })
                    }
                    .draggable(
                        state = draggableState,
                        orientation = Orientation.Horizontal,
                        enabled = !busy,
                        reverseDirection = rtl,
                        onDragStarted = {
                            settle?.cancel()
                            dragging = true
                        },
                        onDragStopped = {
                            dragging = false
                            val crossed = if (engaged) position < 1f - THRESHOLD else position > THRESHOLD
                            if (crossed) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggle()
                                toggleAttempt++
                            } else {
                                settleTo(rest)
                            }
                        },
                    ),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val mid = size.height / 2f
                    val knobPx = with(density) { knob.toPx() }
                    val start = knobPx / 2f
                    val end = width - knobPx / 2f
                    val span = (end - start).coerceAtLeast(1f)
                    val knobCenter = start + position * span
                    val amp = with(density) { WAVE_AMP.toPx() }
                    val wavelength = waveLength(span, with(density) { WAVE_LENGTH.toPx() })
                    val stroke = with(density) { 4.5.dp.toPx() }

                    fun buildPath(from: Float, to: Float) {
                        path.reset()
                        var x = from
                        path.moveTo(x, mid + waveOffset(x - start, amp, wavelength))
                        while (x < to) {
                            x = (x + 2f).coerceAtMost(to)
                            path.lineTo(x, mid + waveOffset(x - start, amp, wavelength))
                        }
                    }

                    scale(if (rtl) -1f else 1f, 1f, pivot = Offset(width / 2f, mid)) {
                        if (knobCenter < end - 1f) {
                            buildPath(knobCenter, end)
                            drawPath(
                                path = path,
                                color = c.onLime.copy(alpha = if (busy) 0.9f else 0.32f),
                                style = Stroke(
                                    width = stroke,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                    pathEffect = if (busy) {
                                        PathEffect.dashPathEffect(
                                            floatArrayOf(10.dp.toPx(), 9.dp.toPx()),
                                            -wavePhase * 19.dp.toPx(),
                                        )
                                    } else {
                                        null
                                    },
                                ),
                            )
                        }
                        if (knobCenter > start + 1f) {
                            buildPath(start, knobCenter)
                            drawPath(
                                path = path,
                                color = c.onLime.copy(alpha = if (engaged) 1f else 0.85f),
                                style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .graphicsLayer {
                            translationX = (if (rtl) -1f else 1f) * position * range
                            translationY = waveOffset(position * range, knobAmp, knobWavelength)
                        }
                        .size(knob)
                        .clip(CircleShape)
                        .background(c.onLime),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(if (engaged) R.drawable.ic_stop_24dp else R.drawable.ic_play_24dp),
                        contentDescription = actionLabel,
                        tint = c.lime,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

private fun waveLength(range: Float, preferred: Float): Float {
    val halves = (range / (preferred / 2f)).roundToInt().coerceAtLeast(1)
    return 2f * range / halves
}

private fun waveOffset(distance: Float, amp: Float, wavelength: Float): Float =
    amp * sin(2f * PI.toFloat() * distance / wavelength)

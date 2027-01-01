package com.v2ray.ang.ui.bento.scenes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.v2ray.ang.ui.bento.Bento
import com.v2ray.ang.ui.bento.SceneState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun AetherGateScene(
    state: SceneState,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    val open = stateOpenness(state)
    val phase = rememberScenePhase(
        animate = !reduceMotion,
        durationMillis = when (state) {
            SceneState.Connecting -> 2600
            SceneState.Connected -> 5200
            SceneState.Idle -> 7200
        },
        label = "aether-gate",
    )

    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    lerp(c.ground, c.stage, 0.35f + 0.35f * open),
                    lerp(c.ground, c.blue.container, 0.45f * open),
                    lerp(c.ground, c.onStage, 0.12f * open),
                    c.ground,
                ),
            ),
        )

        // Soft clouds.
        val cloudColor = Color.White.copy(alpha = 0.07f + 0.05f * open)
        for (layer in 0 until 3) {
            val drift = phase * 2f * PI.toFloat() * (0.4f + layer * 0.18f)
            for (i in 0 until 5) {
                val cx = ((i / 4f + layer * 0.11f + sin(drift + i) * 0.03f) % 1f) * w
                val cy = h * (0.16f + layer * 0.12f) + cos(drift + i * 1.3f) * 7f
                drawOval(
                    color = cloudColor.copy(alpha = cloudColor.alpha * (1f - layer * 0.18f)),
                    topLeft = Offset(cx - w * 0.15f, cy - h * 0.055f),
                    size = Size(w * 0.34f, h * 0.12f),
                )
            }
        }

        val cx = w * 0.5f
        val baseY = h * 0.86f
        val gateW = w * 0.24f
        val gateH = h * 0.56f
        val gateLeft = cx - gateW / 2f
        val gateTop = baseY - gateH
        val archRadius = gateW / 2f

        // Halo behind the gate.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    c.onStage.copy(alpha = 0.24f * open),
                    c.good.copy(alpha = 0.09f * open),
                    Color.Transparent,
                ),
                center = Offset(cx, baseY - gateH * 0.55f),
                radius = w * 0.46f,
            ),
            radius = w * 0.46f,
            center = Offset(cx, baseY - gateH * 0.55f),
        )

        // Gate opening.
        if (open > 0f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(
                        c.onStage.copy(alpha = 0.10f + 0.28f * open),
                        c.good.copy(alpha = 0.08f + 0.24f * open),
                        c.onStage.copy(alpha = 0.03f * open),
                    ),
                    startY = gateTop,
                    endY = baseY,
                ),
                topLeft = Offset(gateLeft + gateW * 0.10f, gateTop + gateW * 0.10f),
                size = Size(gateW * 0.80f, gateH - gateW * 0.10f),
                cornerRadius = CornerRadius(archRadius * 0.76f, archRadius * 0.76f),
            )
        }

        // Arch and pillars.
        val gateStroke = (w * 0.018f).coerceAtLeast(3f)
        drawArc(
            color = c.onStage.copy(alpha = 0.42f + 0.5f * open),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(gateLeft, gateTop),
            size = Size(gateW, gateW),
            style = Stroke(width = gateStroke),
        )
        drawLine(
            color = c.onStage.copy(alpha = 0.42f + 0.5f * open),
            start = Offset(gateLeft, gateTop + archRadius),
            end = Offset(gateLeft, baseY),
            strokeWidth = gateStroke,
        )
        drawLine(
            color = c.onStage.copy(alpha = 0.42f + 0.5f * open),
            start = Offset(gateLeft + gateW, gateTop + archRadius),
            end = Offset(gateLeft + gateW, baseY),
            strokeWidth = gateStroke,
        )
        drawLine(
            color = c.good.copy(alpha = 0.28f + 0.35f * open),
            start = Offset(gateLeft - 8f, baseY),
            end = Offset(gateLeft + gateW + 8f, baseY),
            strokeWidth = 4f,
        )

        // Light rays coming through the open gate.
        if (state != SceneState.Idle || !reduceMotion) {
            val rayCount = 7
            for (i in 0 until rayCount) {
                val spread = (i - (rayCount - 1) / 2f) / ((rayCount - 1) / 2f)
                val rayAlpha = (0.05f + 0.12f * open) * (1f - kotlin.math.abs(spread) * 0.5f)
                val sway = sin((phase * 2f * PI.toFloat()) + i) * 0.035f
                val start = Offset(cx + spread * gateW * 0.28f, gateTop + gateH * 0.20f)
                val end = Offset(cx + (spread + sway) * w * 0.48f, baseY - h * 0.02f)
                drawLine(
                    color = c.onStage.copy(alpha = rayAlpha),
                    start = start,
                    end = end,
                    strokeWidth = if (i % 2 == 0) 3f else 1.5f,
                )
            }
        }

        // Rising motes.
        for (i in 0 until 16) {
            val lane = ((i * 47) % 100) / 100f
            val progress = (phase + i * 0.089f) % 1f
            val x = cx + (lane - 0.5f) * w * 0.46f + sin(progress * 2f * PI.toFloat() + i) * 12f
            val y = baseY - progress * h * 0.62f
            val alpha = (0.20f + 0.5f * open) * (1f - progress * 0.6f)
            drawCircle(
                color = if (i % 3 == 0) c.good.copy(alpha = alpha) else c.onStage.copy(alpha = alpha),
                radius = 1.6f + (i % 3) * 0.8f,
                center = Offset(x, y),
            )
        }

        // Brightness pulse at the gate base.
        val pulse = (sin(phase * 2f * PI.toFloat() * 2f).toFloat() + 1f) / 2f
        drawOval(
            color = c.good.copy(alpha = 0.10f + 0.16f * open * pulse),
            topLeft = Offset(cx - w * 0.28f, baseY - h * 0.025f),
            size = Size(w * 0.56f, h * 0.06f),
        )
    }
}

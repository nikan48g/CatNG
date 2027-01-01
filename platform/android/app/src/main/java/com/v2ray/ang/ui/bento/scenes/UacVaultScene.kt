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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.v2ray.ang.ui.bento.Bento
import com.v2ray.ang.ui.bento.SceneState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun UacVaultScene(
    state: SceneState,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    val open = stateOpenness(state)
    val phase = rememberScenePhase(
        animate = !reduceMotion,
        durationMillis = when (state) {
            SceneState.Connecting -> 1700
            SceneState.Connected -> 3600
            SceneState.Idle -> 6800
        },
        label = "uac-vault",
    )

    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.52f
        val minSide = minOf(w, h)

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    lerp(c.ground, c.coral.container, 0.45f * open),
                    lerp(c.ground, c.stage, 0.30f),
                    c.ground,
                ),
                center = Offset(cx, cy),
                radius = w * 0.75f,
            ),
        )

        // Tunnel depth rings.
        for (i in 0 until 4) {
            val radius = minSide * (0.12f + i * 0.075f)
            drawCircle(
                color = c.line.copy(alpha = 0.16f + i * 0.025f),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 2f),
            )
        }

        // Four lock rings for UAC Xray / Tor / PoW / Direct.
        val ringColors = listOf(c.lime, c.violet.content, c.pink.content, c.cyan.content)
        val ringRadii = listOf(0.215f, 0.285f, 0.355f, 0.425f)
        val spins = listOf(1.0f, -1.35f, 1.7f, -0.8f)
        val sweep = if (state == SceneState.Connected) 300f else if (state == SceneState.Connecting) 220f else 150f
        for (i in 0 until 4) {
            val radius = minSide * ringRadii[i]
            val topLeft = Offset(cx - radius, cy - radius)
            val ringSize = Size(radius * 2f, radius * 2f)
            val start = phase * 360f * spins[i] + i * 55f
            drawArc(
                color = ringColors[i].copy(alpha = 0.18f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = ringSize,
                style = Stroke(width = if (i == 0) 7f else 5f, cap = StrokeCap.Round),
            )
            drawArc(
                color = ringColors[i].copy(alpha = 0.55f + 0.35f * open),
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = ringSize,
                style = Stroke(width = if (i == 0) 7f else 5f, cap = StrokeCap.Round),
            )
            // Tick marker on each ring.
            val angle = (start + sweep) * PI.toFloat() / 180f
            val tx = cx + cos(angle) * radius
            val ty = cy + sin(angle) * radius
            drawCircle(ringColors[i].copy(alpha = 0.75f + 0.2f * open), radius = 4.5f, center = Offset(tx, ty))
        }

        // Vault lock core.
        val coreRadius = minSide * 0.105f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    if (state == SceneState.Connected) c.good else c.surface2,
                    c.ground,
                ),
                center = Offset(cx, cy),
                radius = coreRadius,
            ),
            radius = coreRadius,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = c.good.copy(alpha = 0.35f + 0.55f * open),
            radius = coreRadius,
            center = Offset(cx, cy),
            style = Stroke(width = 3f),
        )

        // Lock body and shackle.
        val bodyW = coreRadius * 0.72f
        val bodyH = coreRadius * 0.56f
        drawRoundRect(
            color = c.ground.copy(alpha = 0.78f),
            topLeft = Offset(cx - bodyW / 2f, cy - bodyH * 0.10f),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawArc(
            color = c.good.copy(alpha = 0.5f + 0.45f * open),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - bodyW * 0.32f, cy - bodyH * 0.62f),
            size = Size(bodyW * 0.64f, bodyH * 0.85f),
            style = Stroke(width = 4f, cap = StrokeCap.Round),
        )
        drawCircle(
            color = c.good.copy(alpha = 0.65f + 0.35f * open),
            radius = bodyH * 0.18f,
            center = Offset(cx, cy + bodyH * 0.12f),
        )

        // Connected pulse rings.
        if (state == SceneState.Connected && !reduceMotion) {
            val pulse = (phase * 2f) % 1f
            val radius = minSide * (0.12f + pulse * 0.38f)
            drawCircle(
                color = c.good.copy(alpha = (1f - pulse) * 0.25f),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 3f),
            )
        }

        // Floating signal particles around the vault.
        for (i in 0 until 12) {
            val angle = phase * 2f * PI.toFloat() * (0.4f + (i % 4) * 0.15f) + i * 0.9f
            val radius = minSide * (0.46f + (i % 3) * 0.035f)
            val x = cx + cos(angle) * radius
            val y = cy + sin(angle) * radius
            drawCircle(
                color = ringColors[i % ringColors.size].copy(alpha = 0.28f + 0.28f * open),
                radius = 1.8f,
                center = Offset(x, y),
            )
        }
    }
}

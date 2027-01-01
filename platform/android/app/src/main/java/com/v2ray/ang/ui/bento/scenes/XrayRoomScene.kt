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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun XrayRoomScene(
    state: SceneState,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    val open = stateOpenness(state)
    val phase = rememberScenePhase(
        animate = !reduceMotion,
        durationMillis = when (state) {
            SceneState.Connecting -> 1500
            SceneState.Connected -> 3200
            SceneState.Idle -> 5200
        },
        label = "xray-scan",
    )

    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    c.ground,
                    lerp(c.ground, c.stage, 0.42f * open),
                    lerp(c.ground, c.good, 0.08f * open),
                    c.ground,
                ),
            ),
        )

        val roomLeft = w * 0.10f
        val roomTop = h * 0.20f
        val roomW = w * 0.80f
        val roomH = h * 0.62f
        val cols = 8
        val rows = 5
        val cellW = roomW / cols
        val cellH = roomH / rows

        val pingPong = 1f - abs(phase * 2f - 1f)
        val scanX = if (reduceMotion) w * 0.55f else (0.08f + pingPong * 0.84f) * w

        // Cutaway block room.
        for (col in 0 until cols) {
            for (row in 0 until rows) {
                val left = roomLeft + col * cellW
                val top = roomTop + row * cellH
                val shade = ((col * 31 + row * 17) % 5) / 100f
                drawRect(
                    color = lerp(c.surface2, c.ground, 0.35f + row * 0.06f).copy(alpha = 0.45f + shade),
                    topLeft = Offset(left, top),
                    size = Size(cellW - 2f, cellH - 2f),
                )
                drawRect(
                    color = c.line.copy(alpha = 0.35f),
                    topLeft = Offset(left, top),
                    size = Size(cellW, cellH),
                    style = Stroke(width = 1f),
                )
                val ore = (col * 7 + row * 11 + col * row) % 9 == 0
                if (ore) {
                    val cx = left + cellW / 2f
                    val cy = top + cellH / 2f
                    val glow = (1f - abs(cx - scanX) / (w * 0.32f)).coerceIn(0f, 1f)
                    val alpha = (0.16f + 0.55f * glow + 0.18f * open).coerceAtMost(0.92f)
                    drawRoundRect(
                        color = c.good.copy(alpha = alpha),
                        topLeft = Offset(left + cellW * 0.18f, top + cellH * 0.18f),
                        size = Size(cellW * 0.64f, cellH * 0.64f),
                        cornerRadius = CornerRadius(5f, 5f),
                    )
                    drawCircle(
                        color = c.good.copy(alpha = alpha * 0.55f),
                        radius = cellW * 0.16f,
                        center = Offset(cx, cy),
                    )
                }
            }
        }

        // Hidden server racks and wiring.
        val rackColors = listOf(c.good, c.cyan.content, c.pink.content)
        for (i in 0 until 3) {
            val rackX = roomLeft + roomW * (0.16f + i * 0.31f)
            val rackTop = roomTop + roomH * 0.30f
            val rackW = roomW * 0.13f
            val rackH = roomH * 0.46f
            drawRoundRect(
                color = c.ground.copy(alpha = 0.72f),
                topLeft = Offset(rackX, rackTop),
                size = Size(rackW, rackH),
                cornerRadius = CornerRadius(8f, 8f),
            )
            drawRoundRect(
                color = c.good.copy(alpha = 0.34f + 0.35f * open),
                topLeft = Offset(rackX, rackTop),
                size = Size(rackW, rackH),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(width = 2f),
            )
            for (led in 0 until 4) {
                val blink = (sin((phase * 8f + led + i * 1.7f) * PI).toFloat() + 1f) / 2f
                drawCircle(
                    color = rackColors[led % rackColors.size].copy(alpha = 0.35f + blink * 0.55f),
                    radius = 2.6f,
                    center = Offset(rackX + rackW * 0.28f + (led % 2) * rackW * 0.42f, rackTop + rackH * (0.18f + led * 0.18f)),
                )
            }
            val floorY = roomTop + roomH
            drawLine(
                color = c.line.copy(alpha = 0.6f),
                start = Offset(rackX + rackW * 0.5f, rackTop + rackH),
                end = Offset(rackX + rackW * 0.5f, floorY),
                strokeWidth = 2f,
            )
        }

        // X-ray scan band.
        drawRect(
            color = c.good.copy(alpha = if (state == SceneState.Connected) 0.11f else 0.06f),
            topLeft = Offset(scanX - 34f, roomTop),
            size = Size(68f, roomH),
        )
        drawLine(
            color = c.good.copy(alpha = 0.75f),
            start = Offset(scanX, roomTop),
            end = Offset(scanX, roomTop + roomH),
            strokeWidth = 3f,
        )
        drawLine(
            color = Color.White.copy(alpha = 0.35f),
            start = Offset(scanX, roomTop),
            end = Offset(scanX, roomTop + roomH),
            strokeWidth = 1f,
        )

        // Dust motes inside the cutaway.
        for (i in 0 until 14) {
            val base = ((i * 53) % 100) / 100f
            val angle = phase * 2f * PI.toFloat() * (1f + (i % 3) * 0.4f) + i
            val x = roomLeft + roomW * (0.08f + base * 0.84f) + cos(angle) * 10f
            val y = roomTop + roomH * ((phase + i * 0.137f) % 1f)
            drawCircle(
                color = c.onStage.copy(alpha = 0.16f + 0.16f * open),
                radius = 1.8f + (i % 3) * 0.7f,
                center = Offset(x, y),
            )
        }
    }
}

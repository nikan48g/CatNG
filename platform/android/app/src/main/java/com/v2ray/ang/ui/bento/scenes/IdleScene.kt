package com.v2ray.ang.ui.bento.scenes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.v2ray.ang.ui.bento.Bento
import com.v2ray.ang.ui.bento.SceneState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun IdleScene(
    state: SceneState,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    val phase = rememberScenePhase(
        animate = !reduceMotion,
        durationMillis = 9000,
        label = "idle-scene",
    )
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val minSide = minOf(w, h)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    lerp(c.ground, c.stage, 0.5f),
                    lerp(c.ground, c.surface2, 0.4f),
                    c.ground,
                ),
                center = Offset(cx, cy),
                radius = w * 0.7f,
            ),
        )

        // Slow orbit ring and dots.
        val orbit = minSide * 0.34f
        drawCircle(
            color = c.good.copy(alpha = 0.18f),
            radius = orbit,
            center = Offset(cx, cy),
            style = Stroke(width = 2f),
        )
        for (i in 0 until 8) {
            val angle = phase * 2f * PI.toFloat() + i * (PI.toFloat() / 4f)
            val x = cx + cos(angle) * orbit
            val y = cy + sin(angle) * orbit
            drawCircle(
                color = if (i % 2 == 0) c.good.copy(alpha = 0.75f) else c.cyan.content.copy(alpha = 0.55f),
                radius = 2.5f,
                center = Offset(x, y),
            )
        }

        // Centre emblem blocks.
        val block = minSide * 0.15f
        drawRoundRect(
            color = c.surface2.copy(alpha = 0.9f),
            topLeft = Offset(cx - block, cy - block),
            size = Size(block * 2f, block * 2f),
            cornerRadius = CornerRadius(block * 0.55f, block * 0.55f),
        )
        drawRoundRect(
            color = c.good.copy(alpha = 0.55f),
            topLeft = Offset(cx - block, cy - block),
            size = Size(block * 2f, block * 2f),
            cornerRadius = CornerRadius(block * 0.55f, block * 0.55f),
            style = Stroke(width = 2.5f),
        )
        drawLine(
            color = c.good.copy(alpha = 0.8f),
            start = Offset(cx - block * 0.35f, cy + block * 0.1f),
            end = Offset(cx, cy - block * 0.35f),
            strokeWidth = 4f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = c.good.copy(alpha = 0.8f),
            start = Offset(cx, cy - block * 0.35f),
            end = Offset(cx + block * 0.38f, cy + block * 0.15f),
            strokeWidth = 4f,
            cap = StrokeCap.Round,
        )
    }
}

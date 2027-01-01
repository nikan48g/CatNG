package com.v2ray.ang.ui.bento.scenes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
internal fun DnsRootsScene(
    state: SceneState,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    val open = stateOpenness(state)
    val phase = rememberScenePhase(
        animate = !reduceMotion,
        durationMillis = when (state) {
            SceneState.Connecting -> 1900
            SceneState.Connected -> 4200
            SceneState.Idle -> 7000
        },
        label = "dns-roots",
    )

    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val groundY = h * 0.86f
        val rootX = cx
        val rootY = h * 0.72f

        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    lerp(c.ground, c.cyan.container, 0.32f * open),
                    lerp(c.ground, c.cyan.container, 0.12f * open),
                    c.ground,
                ),
            ),
        )

        // Root network / constellation nodes.
        val nodes = listOf(
            Offset(0.10f, 0.30f),
            Offset(0.25f, 0.20f),
            Offset(0.42f, 0.28f),
            Offset(0.58f, 0.22f),
            Offset(0.76f, 0.30f),
            Offset(0.90f, 0.24f),
            Offset(0.18f, 0.46f),
            Offset(0.36f, 0.40f),
            Offset(0.64f, 0.41f),
            Offset(0.82f, 0.48f),
            Offset(0.50f, 0.18f),
        )
        val points = nodes.map { Offset(it.x * w, it.y * h) }

        // Branching links toward the resolver root.
        points.forEachIndexed { index, point ->
            val mid = Offset((point.x + rootX) / 2f, (point.y + rootY) / 2f + ((index % 3) - 1) * h * 0.035f)
            drawLine(
                color = c.cyan.content.copy(alpha = 0.14f + 0.12f * open),
                start = point,
                end = mid,
                strokeWidth = 2f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = c.cyan.content.copy(alpha = 0.14f + 0.12f * open),
                start = mid,
                end = Offset(rootX, rootY),
                strokeWidth = 2f,
                cap = StrokeCap.Round,
            )
            // Sonar pulse travelling from each resolver node to the root.
            val travel = (phase + index * 0.081f) % 1f
            val px = point.x + (rootX - point.x) * travel
            val py = point.y + (rootY - point.y) * travel
            drawCircle(
                color = c.good.copy(alpha = (0.55f + 0.35f * open) * (1f - travel * 0.6f)),
                radius = 2.6f,
                center = Offset(px, py),
            )
        }

        // Sonar rings from the resolver root.
        for (ring in 0 until 3) {
            val pulse = ((phase + ring * 0.33f) % 1f)
            val radius = h * (0.08f + pulse * 0.32f)
            drawCircle(
                color = c.lime.copy(alpha = (1f - pulse) * (0.14f + 0.18f * open)),
                radius = radius,
                center = Offset(rootX, rootY),
                style = Stroke(width = 2.5f),
            )
        }

        // Root node.
        val rootRadius = h * 0.065f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(if (state == SceneState.Connected) c.lime else c.cyan.content, c.stage),
                center = Offset(rootX, rootY),
                radius = rootRadius * 1.4f,
            ),
            radius = rootRadius,
            center = Offset(rootX, rootY),
        )
        // Root legs.
        for (i in -2..2) {
            val endX = rootX + i * w * 0.085f
            val endY = groundY + (if (i % 2 == 0) 0f else h * 0.025f)
            drawLine(
                color = c.cyan.content.copy(alpha = 0.28f + 0.2f * open),
                start = Offset(rootX + i * 3f, rootY + rootRadius * 0.45f),
                end = Offset(endX, endY),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round,
            )
        }

        // Resolver nodes and glints.
        points.forEachIndexed { index, point ->
            val blink = (sin(phase * 2f * PI.toFloat() * (1.2f + index % 3 * 0.3f) + index).toFloat() + 1f) / 2f
            drawCircle(
                color = c.cyan.container.copy(alpha = 0.85f),
                radius = h * 0.024f,
                center = point,
            )
            drawCircle(
                color = if (index % 3 == 0) c.lime else c.cyan.content,
                radius = h * 0.012f + blink * 1.6f,
                center = point,
            )
            drawCircle(
                color = c.cyan.content.copy(alpha = 0.14f + blink * 0.18f),
                radius = h * 0.045f,
                center = point,
                style = Stroke(width = 1.5f),
            )
        }

        // Scattered DNS packet dust.
        for (i in 0 until 12) {
            val ox = ((i * 41) % 100) / 100f
            val oy = ((i * 67) % 100) / 100f
            val travel = (phase + i * 0.127f) % 1f
            drawCircle(
                color = c.cyan.content.copy(alpha = (0.12f + 0.16f * open) * (1f - travel)),
                radius = 1.4f + (i % 2),
                center = Offset(w * ox, h * oy * 0.8f + sin(travel * 2f * PI.toFloat() + i) * 4f),
            )
        }
    }
}

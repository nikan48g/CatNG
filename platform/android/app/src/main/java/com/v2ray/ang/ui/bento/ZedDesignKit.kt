package com.v2ray.ang.ui.bento

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Visual recipes ported from ZedSecure's Glass and Noir design kits (AGPL-3.0, CluvexStudio):
 * rim lights, top highlights, glass wallpapers and Noir's accent glow.
 */
object ZedDesignKit {
    // GlassPalette values (Clear material, glassLists on) for dark and light.
    fun rimHi(dark: Boolean): Color = if (dark) Color(0x94FFFFFF) else Color.White
    fun rimMid(dark: Boolean): Color = if (dark) Color(0x12FFFFFF) else Color(0x47FFFFFF)
    fun rimLo(dark: Boolean): Color = if (dark) Color(0x42FFFFFF) else Color(0xCCFFFFFF)
    fun highlight(dark: Boolean): Color = if (dark) Color(0x38FFFFFF) else Color(0xF2FFFFFF)

    fun rimBrush(dark: Boolean): Brush = Brush.linearGradient(
        0f to rimHi(dark),
        0.28f to rimMid(dark),
        0.48f to Color.Transparent,
        0.64f to Color.Transparent,
        1f to rimLo(dark),
    )

    /** GlassWallpaper.Live from ZedSecure's GlassTheme. */
    fun DrawScope.drawGlassWallpaper(dark: Boolean) {
        drawRect(
            Brush.verticalGradient(
                0f to (if (dark) Color(0xFF17191E) else Color(0xFFE4E8EF)),
                0.52f to (if (dark) Color(0xFF0B0C0F) else Color(0xFFECEEF3)),
                1f to (if (dark) Color.Black else Color(0xFFF2F2F7)),
            ),
        )
    }

    /** Noir's accent glow behind the board. */
    fun DrawScope.drawNoirGlow(accent: Color, dark: Boolean) {
        drawRect(if (dark) Color.Black else Color(0xFFF7F7F4))
        val center = Offset(size.width * 0.5f, 0f)
        val radius = size.width * 0.9f
        drawCircle(
            Brush.radialGradient(
                0f to accent.copy(alpha = if (dark) 0.16f else 0.10f),
                0.55f to accent.copy(alpha = if (dark) 0.04f else 0.03f),
                1f to Color.Transparent,
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
    }
}

fun Modifier.glassRim(shape: Shape, dark: Boolean, width: Dp = 1.dp): Modifier =
    border(width, ZedDesignKit.rimBrush(dark), shape)

/** ZedSecure's glassHighlight: the inner edge highlight drawn just inside the shape. */
fun Modifier.glassHighlight(shape: Shape, color: Color, thickness: Dp = 1.dp): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val inner = Path().apply { addOutline(outline) }
    val shifted = Path().apply {
        addOutline(outline)
        translate(Offset(0f, thickness.toPx()))
    }
    onDrawWithContent {
        clipPath(inner) {
            clipPath(shifted, ClipOp.Difference) { drawRect(color) }
        }
        drawContent()
    }
}

fun Modifier.glassSurface(shape: Shape, dark: Boolean): Modifier =
    this
        .glassHighlight(shape, ZedDesignKit.highlight(dark))
        .glassRim(shape, dark)

/** Design-aware background decorators used by BentoCard. */
fun Modifier.zedCardSurface(
    tone: BentoTone,
    shape: Shape,
    design: String,
    dark: Boolean,
): Modifier {
    val base = clip(shape).background(tone.container)
    return when (design) {
        BentoDesigns.GLASS -> base.glassSurface(shape, dark)
        BentoDesigns.NOIR -> base.border(1.dp, Color(0xFF2A2A2A), shape)
        BentoDesigns.PIXEL -> base.border(0.5.dp, Color.White.copy(alpha = if (dark) 0.06f else 0.10f), shape)
        BentoDesigns.CLASSIC -> base.border(1.dp, if (dark) Color(0xFF3A3A3F) else Color(0xFFE0E0E4), shape)
        else -> base
    }
}

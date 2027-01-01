package com.v2ray.ang.ui.bento

import androidx.compose.ui.graphics.Color

/**
 * Look presets modelled on ZedSecure's app designs. Their colour values are taken from
 * ZedSecure's own sources (GlassPalette/IosColors and NoirPalette) so the palettes match the
 * ZedSecure app.
 */
object BentoDesigns {
    const val BENTO = "bento"
    const val PIXEL = "pixel"
    const val CLASSIC = "classic"
    const val GLASS = "glass"
    const val NOIR = "noir"
    val DESIGNS = listOf(BENTO, PIXEL, CLASSIC, GLASS, NOIR)

    fun normalize(design: String?): String =
        design?.trim()?.lowercase()?.takeIf { it in DESIGNS } ?: BENTO

    fun colors(design: String, palette: String, dark: Boolean, seed: Color, amoled: Boolean): BentoColors =
        when (normalize(design)) {
            PIXEL -> ZedBentoPalettes.of("accent", dark, Color(0xFF6750A4), amoled)
            CLASSIC -> ZedBentoPalettes.of("brand", dark, seed, amoled)
            GLASS -> glass(dark)
            NOIR -> noir()
            else -> BentoPalettes.brand(dark, accent = seed.takeIf { it != Color(0xFF7C5CFF) }, amoled = amoled)
                .let { if (palette == "emerald") it else ZedBentoPalettes.of(palette, dark, seed, amoled) }
        }

    /** ZedSecure Glass palette defaults (Clear material, Blue tint, dark/light values). */
    private fun glass(dark: Boolean): BentoColors {
        val tileAlpha = if (dark) 0.72f else 0.80f
        return BentoColors(
            dark = dark,
            ground = Color.Transparent,
            // GlassPalette defaults: dark cell/module 0x612C2C30, light 0x80FFFFFF.
            surface = if (dark) Color(0x612C2C30) else Color(0x80FFFFFF),
            surface2 = if (dark) Color(0x661E1E20) else Color(0x61FFFFFF),
            line = if (dark) Color(0x1FFFFFFF) else Color(0x293C3C43),
            ink = if (dark) Color.White else Color.Black,
            muted = if (dark) Color(0x9EEBEBF5) else Color(0x9E3C3C43),
            stage = if (dark) Color(0x661C1C1E) else Color(0x61E5E5EA),
            onStage = if (dark) Color.White else Color.Black,
            chipOnStage = Color(0x1FFFFFFF),
            goodOnStage = Color(0xFF30D158),
            lime = if (dark) Color(0xFF0091FF) else Color(0xFF0088FF),
            onLime = Color.White,
            blue = BentoTone(
                (if (dark) Color(0xFF0A3D66) else Color(0xFFD6E9FF)).copy(alpha = tileAlpha),
                if (dark) Color(0xFF8FD3FF) else Color(0xFF0050A8),
            ),
            violet = BentoTone(
                (if (dark) Color(0xFF2A1E52) else Color(0xFFE7DCFF)).copy(alpha = tileAlpha),
                if (dark) Color(0xFFC9B8FF) else Color(0xFF3F2494),
            ),
            cyan = BentoTone(
                (if (dark) Color(0xFF0A3B40) else Color(0xFFC7EEF0)).copy(alpha = tileAlpha),
                if (dark) Color(0xFF8FE8F0) else Color(0xFF0B4D55),
            ),
            pink = BentoTone(
                (if (dark) Color(0xFF4A1730) else Color(0xFFFFD9E7)).copy(alpha = tileAlpha),
                if (dark) Color(0xFFFF9EC4) else Color(0xFF7A1845),
            ),
            coral = BentoTone(
                (if (dark) Color(0xFF4A2418) else Color(0xFFFFDCCD)).copy(alpha = tileAlpha),
                if (dark) Color(0xFFFFB08A) else Color(0xFF7A2F14),
            ),
            good = if (dark) Color(0xFF30D158) else Color(0xFF34C759),
            mid = if (dark) Color(0xFFFFD600) else Color(0xFFFFCC00),
            bad = if (dark) Color(0xFFFF453A) else Color(0xFFFF3B30),
            selected = if (dark) Color(0x661C1C1E) else Color(0x66E5E5EA),
            dock = if (dark) Color(0xCC1E1E20) else Color(0xCCFFFFFF),
            dockLine = if (dark) Color(0x1FFFFFFF) else Color(0x1A000000),
            danger = if (dark) Color(0xFF3A1A1A) else Color(0xFFFFE5E5),
            onDanger = if (dark) Color(0xFFFF9A94) else Color(0xFFB3261E),
        )
    }

    /** ZedSecure Noir palette defaults (Black ground, Lime accent). */
    private fun noir(): BentoColors {
        val accent = Color(0xFFC7F24E)
        val onAccent = Color(0xFF0A0A0A)
        val raised = Color(0xFF0C0C0C)
        val raised2 = Color(0xFF151515)
        val raised3 = Color(0xFF1F1F1F)
        val line = Color(0xFF1A1A1A)
        val line2 = Color(0xFF2A2A2A)
        val text = Color(0xFFF2F2EF)
        val text2 = Color(0xFF9A9A96)
        val text3 = Color(0xFF5C5C58)
        return BentoColors(
            dark = true,
            ground = Color.Transparent,
            surface = raised,
            surface2 = raised2,
            line = line2,
            ink = text,
            muted = text2,
            stage = raised2,
            onStage = text,
            chipOnStage = Color.White.copy(alpha = 0.10f),
            goodOnStage = Color(0xFF8BDB7F),
            lime = accent,
            onLime = onAccent,
            blue = BentoTone(raised3, Color(0xFF8FD3FF)),
            violet = BentoTone(raised3, Color(0xFFB9A6FF)),
            cyan = BentoTone(raised3, Color(0xFF7EF0C6)),
            pink = BentoTone(raised3, Color(0xFFFF8FB4)),
            coral = BentoTone(raised3, Color(0xFFFF9A62)),
            good = Color(0xFF8BDB7F),
            mid = Color(0xFFF2B84B),
            bad = Color(0xFFFF6B5E),
            selected = raised2,
            dock = raised,
            dockLine = line,
            danger = Color(0xFFFF6B5E),
            onDanger = Color(0xFF0A0A0A),
        )
    }
}

/** Current look, read by [BentoShapes] so corners follow the selected design. */
object BentoDesignState {
    @Volatile var design: String = BentoDesigns.BENTO
}

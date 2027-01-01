package com.v2ray.ang.ui.bento

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

@Immutable
data class BentoTone(val container: Color, val content: Color)

enum class BentoToneKind { Stage, Lime, Blue, Violet, Cyan, Pink, Coral, Surface }

@Immutable
data class BentoColors(
    val dark: Boolean,
    val ground: Color,
    val surface: Color,
    val surface2: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val stage: Color,
    val onStage: Color,
    val chipOnStage: Color,
    val goodOnStage: Color,
    val lime: Color,
    val onLime: Color,
    val blue: BentoTone,
    val violet: BentoTone,
    val cyan: BentoTone,
    val pink: BentoTone,
    val coral: BentoTone,
    val good: Color,
    val mid: Color,
    val bad: Color,
    val selected: Color,
    val dock: Color,
    val dockLine: Color,
    val danger: Color,
    val onDanger: Color,
) {
    val stageTone: BentoTone get() = BentoTone(stage, onStage)
    val limeTone: BentoTone get() = BentoTone(lime, onLime)
    val surfaceTone: BentoTone get() = BentoTone(surface, ink)
    val homeTone: BentoTone get() = BentoTone(lerp(surface, stage, if (dark) 0.34f else 0.14f), ink)

    fun tone(kind: BentoToneKind): BentoTone = when (kind) {
        BentoToneKind.Stage -> stageTone
        BentoToneKind.Lime -> limeTone
        BentoToneKind.Blue -> blue
        BentoToneKind.Violet -> violet
        BentoToneKind.Cyan -> cyan
        BentoToneKind.Pink -> pink
        BentoToneKind.Coral -> coral
        BentoToneKind.Surface -> surfaceTone
    }

    fun pingColor(ms: Int): Color = when {
        ms <= 0 -> bad
        ms < 300 -> good
        ms < 800 -> mid
        else -> bad
    }
}

object BentoPalettes {

    fun brand(dark: Boolean, accent: Color? = null, amoled: Boolean = false): BentoColors {
        var base = if (dark) BrandDark else BrandLight
        if (amoled && dark) {
            base = base.copy(
                ground = Color.Black,
                surface = Color(0xFF111015),
                surface2 = Color(0xFF1B1A21),
                dock = Color(0xFF141319),
            )
        }
        if (accent == null) return base
        return base.copy(
            lime = accent,
            onLime = if (accent.luminance() > 0.5f) Color(0xFF052E16) else Color.White,
        )
    }

    private val BrandDark = BentoColors(
        dark = true,
        ground = Color(0xFF09090B),
        surface = Color(0xFF151519),
        surface2 = Color(0xFF202026),
        line = Color(0xFF34343D),
        ink = Color(0xFFFAFAFC),
        muted = Color(0xFFA1A1AA),
        stage = Color(0xFF064E3B),
        onStage = Color(0xFFECFDF5),
        chipOnStage = Color(0x1FFFFFFF),
        goodOnStage = Color(0xFF6EE7B7),
        lime = Color(0xFF4ADE80),
        onLime = Color(0xFF052E16),
        blue = BentoTone(Color(0xFF15294A), Color(0xFFCFE1FF)),
        violet = BentoTone(Color(0xFF2A2352), Color(0xFFDDD5FF)),
        cyan = BentoTone(Color(0xFF103D3A), Color(0xFFB3F1EC)),
        pink = BentoTone(Color(0xFF4A1C35), Color(0xFFFFD0E5)),
        coral = BentoTone(Color(0xFF4A251D), Color(0xFFFFD3C6)),
        good = Color(0xFF34D399),
        mid = Color(0xFFFBBF24),
        bad = Color(0xFFF87171),
        selected = Color(0xFF0D3B2B),
        dock = Color(0xFF1A1A1F),
        dockLine = Color(0x24FFFFFF),
        danger = Color(0xFFF87171),
        onDanger = Color(0xFF450A0A),
    )

    private val BrandLight = BentoColors(
        dark = false,
        ground = Color(0xFFF7F7F5),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFECECE8),
        line = Color(0xFFD4D4D8),
        ink = Color(0xFF09090B),
        muted = Color(0xFF52525B),
        stage = Color(0xFF065F46),
        onStage = Color(0xFFECFDF5),
        chipOnStage = Color(0x24FFFFFF),
        goodOnStage = Color(0xFF34D399),
        lime = Color(0xFF047857),
        onLime = Color(0xFFFFFFFF),
        blue = BentoTone(Color(0xFFD4E4FF), Color(0xFF123A70)),
        violet = BentoTone(Color(0xFFE3DBFF), Color(0xFF36268A)),
        cyan = BentoTone(Color(0xFFC6F1ED), Color(0xFF0B4A45)),
        pink = BentoTone(Color(0xFFFFD6E7), Color(0xFF6E1543)),
        coral = BentoTone(Color(0xFFFFDCCD), Color(0xFF6D2914)),
        good = Color(0xFF059669),
        mid = Color(0xFFB45309),
        bad = Color(0xFFDC2626),
        selected = Color(0xFFD1FAE5),
        dock = Color(0xFFFFFFFF),
        dockLine = Color(0x1A09090B),
        danger = Color(0xFFFEE2E2),
        onDanger = Color(0xFF7F1D1D),
    )
}

@Immutable
data class BentoStyle(
    val colors: BentoColors,
    val reduceMotion: Boolean = false,
)

val LocalBentoStyle = staticCompositionLocalOf { BentoStyle(BentoPalettes.brand(true)) }

object Bento {
    val colors: BentoColors
        @Composable @ReadOnlyComposable get() = LocalBentoStyle.current.colors

    val reduceMotion: Boolean
        @Composable @ReadOnlyComposable get() = LocalBentoStyle.current.reduceMotion
}

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

fun bentoColorScheme(c: BentoColors): ColorScheme =
    if (c.dark) {
        darkColorScheme(
            primary = c.lime,
            onPrimary = c.onLime,
            primaryContainer = c.stage,
            onPrimaryContainer = c.onStage,
            inversePrimary = c.stage,
            secondary = c.cyan.content,
            onSecondary = c.cyan.container,
            secondaryContainer = c.cyan.container,
            onSecondaryContainer = c.cyan.content,
            tertiary = c.pink.content,
            onTertiary = c.pink.container,
            tertiaryContainer = c.pink.container,
            onTertiaryContainer = c.pink.content,
            background = c.ground,
            onBackground = c.ink,
            surface = c.ground,
            onSurface = c.ink,
            surfaceVariant = c.surface2,
            onSurfaceVariant = c.muted,
            surfaceTint = c.lime,
            inverseSurface = c.ink,
            inverseOnSurface = c.ground,
            error = c.danger,
            onError = c.onDanger,
            errorContainer = c.coral.container,
            onErrorContainer = c.coral.content,
            outline = c.muted,
            outlineVariant = c.line,
            scrim = Color.Black,
            surfaceBright = c.surface2,
            surfaceDim = c.ground,
            surfaceContainerLowest = c.ground,
            surfaceContainerLow = c.surface,
            surfaceContainer = c.surface,
            surfaceContainerHigh = c.surface2,
            surfaceContainerHighest = lerp(c.surface2, c.line, 0.25f),
        )
    } else {
        lightColorScheme(
            primary = c.lime,
            onPrimary = c.onLime,
            primaryContainer = c.selected,
            onPrimaryContainer = c.ink,
            inversePrimary = c.lime,
            secondary = c.lime,
            onSecondary = c.onLime,
            secondaryContainer = c.selected,
            onSecondaryContainer = c.ink,
            tertiary = c.mid,
            onTertiary = c.onLime,
            tertiaryContainer = c.surface2,
            onTertiaryContainer = c.ink,
            background = c.ground,
            onBackground = c.ink,
            surface = c.ground,
            onSurface = c.ink,
            surfaceVariant = c.surface2,
            onSurfaceVariant = c.muted,
            surfaceTint = c.lime,
            inverseSurface = c.ink,
            inverseOnSurface = c.ground,
            error = c.bad,
            onError = Color.White,
            errorContainer = c.danger,
            onErrorContainer = c.onDanger,
            outline = c.muted,
            outlineVariant = c.line,
            scrim = Color.Black,
            surfaceBright = c.ground,
            surfaceDim = c.surface2,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = c.surface,
            surfaceContainer = c.surface,
            surfaceContainerHigh = c.surface,
            surfaceContainerHighest = c.surface2,
        )
    }

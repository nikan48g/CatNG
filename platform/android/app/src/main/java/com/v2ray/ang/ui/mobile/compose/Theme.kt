package com.v2ray.ang.ui.mobile.compose

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.handler.AppNotificationManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.ui.bento.BentoPalettes
import com.v2ray.ang.ui.bento.BentoStyle
import com.v2ray.ang.ui.bento.LocalBentoStyle
import com.v2ray.ang.ui.bento.bentoColorScheme
import com.v2ray.ang.ui.bento.rememberReduceMotion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// ---------------------------------------------------------------------------
// CatNG palette - a modern black system: near-black neutral surfaces, crisp
// white type and one emerald signal accent. Light mode is a quiet paper-white
// twin for users who switch, while dark is the default main theme.
// ---------------------------------------------------------------------------

private val LightColor = lightColorScheme(
    primary = Color(0xFF047857),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF047857),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFFB45309),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF09090B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF09090B),
    surfaceVariant = Color(0xFFF4F4F5),
    onSurfaceVariant = Color(0xFF52525B),
    outline = Color(0xFFA1A1AA),
    outlineVariant = Color(0xFFE4E4E7),
    inverseSurface = Color(0xFF18181B),
    inverseOnSurface = Color(0xFFFAFAFA),
    inversePrimary = Color(0xFF4ADE80),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF047857),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7F8),
    surfaceContainer = Color(0xFFF1F1F3),
    surfaceContainerHigh = Color(0xFFEBEBED),
    surfaceContainerHighest = Color(0xFFE4E4E7),
)

private val DarkColor = darkColorScheme(
    primary = Color(0xFF4ADE80),
    onPrimary = Color(0xFF052E16),
    primaryContainer = Color(0xFF0D3B2B),
    onPrimaryContainer = Color(0xFFBBF7D0),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF052E16),
    secondaryContainer = Color(0xFF113B2D),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF4A3512),
    onTertiaryContainer = Color(0xFFFEF3C7),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5B1818),
    onErrorContainer = Color(0xFFFEE2E2),
    background = Color(0xFF09090B),
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF101012),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF1C1C20),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF52525B),
    outlineVariant = Color(0xFF27272A),
    inverseSurface = Color(0xFFFAFAFA),
    inverseOnSurface = Color(0xFF18181B),
    inversePrimary = Color(0xFF047857),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF4ADE80),
    surfaceContainerLowest = Color(0xFF070709),
    surfaceContainerLow = Color(0xFF121214),
    surfaceContainer = Color(0xFF17171A),
    surfaceContainerHigh = Color(0xFF1E1E22),
    surfaceContainerHighest = Color(0xFF27272B),
)

// Semantic Colors (theme-aware inside composables)
val colorPing: Color
    @Composable @ReadOnlyComposable get() = if (LocalDarkTheme.current) Color(0xFF34D399) else Color(0xFF059669)
val colorPingRed: Color
    @Composable @ReadOnlyComposable get() = if (LocalDarkTheme.current) Color(0xFFF87171) else Color(0xFFDC2626)
val colorConfigType: Color
    @Composable @ReadOnlyComposable get() = if (LocalDarkTheme.current) Color(0xFF93C5FD) else Color(0xFF2563EB)

// Plain constants kept for non-composable draw scopes (TV UI).
val colorFabActive = Color(0xFF34D399)
val colorFabInactiveLight = Color(0xFFA1A1AA)
val colorFabInactiveDark = Color(0xFF3F3F46)
val dividerColorLight = Color(0xFFE4E4E7)
val dividerColorDark = Color(0xFF232327)

// Emerald signal gradient for the connect control while the service runs.
val accentGradientStart = Color(0xFF4ADE80)
val accentGradientEnd = Color(0xFF10B981)

// ---------------------------------------------------------------------------
// Typography - Vazirmatn covers both Persian and Latin cleanly.
// ---------------------------------------------------------------------------
val CatFontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

private val BaseTypography = Typography()
private fun TextStyle.brand() = copy(fontFamily = CatFontFamily)

val CatTypography = Typography(
    displayLarge = BaseTypography.displayLarge.brand(),
    displayMedium = BaseTypography.displayMedium.brand(),
    displaySmall = BaseTypography.displaySmall.brand(),
    headlineLarge = BaseTypography.headlineLarge.brand(),
    headlineMedium = BaseTypography.headlineMedium.brand(),
    headlineSmall = BaseTypography.headlineSmall.brand(),
    titleLarge = BaseTypography.titleLarge.brand(),
    titleMedium = BaseTypography.titleMedium.brand(),
    titleSmall = BaseTypography.titleSmall.brand(),
    bodyLarge = BaseTypography.bodyLarge.brand(),
    bodyMedium = BaseTypography.bodyMedium.brand(),
    bodySmall = BaseTypography.bodySmall.brand(),
    labelLarge = BaseTypography.labelLarge.brand(),
    labelMedium = BaseTypography.labelMedium.brand(),
    labelSmall = BaseTypography.labelSmall.brand(),
)

val CatShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

object ThemeManager {
    const val DEFAULT_THEME_MODE = "2" // Dark is CatNG's main theme.

    private val _themeMode = MutableStateFlow(
        MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, DEFAULT_THEME_MODE) ?: DEFAULT_THEME_MODE
    )
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _dynamicColorEnabled = MutableStateFlow(
        MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)
    )
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    private val _palette = MutableStateFlow(
        MmkvManager.decodeSettingsString(AppConfig.PREF_BENTO_PALETTE, DEFAULT_PALETTE) ?: DEFAULT_PALETTE
    )
    val palette: StateFlow<String> = _palette.asStateFlow()

    private val _amoled = MutableStateFlow(
        MmkvManager.decodeSettingsBool(AppConfig.PREF_BENTO_AMOLED, false)
    )
    val amoled: StateFlow<Boolean> = _amoled.asStateFlow()

    private val _design = MutableStateFlow(
        com.v2ray.ang.ui.bento.BentoDesigns.normalize(MmkvManager.decodeSettingsString(AppConfig.PREF_BENTO_DESIGN, com.v2ray.ang.ui.bento.BentoDesigns.BENTO))
    )
    val design: StateFlow<String> = _design.asStateFlow()

    const val DEFAULT_PALETTE = "emerald"

    fun setDesign(design: String) {
        val value = com.v2ray.ang.ui.bento.BentoDesigns.normalize(design)
        MmkvManager.encodeSettings(AppConfig.PREF_BENTO_DESIGN, value)
        _design.value = value
    }

    fun setThemeMode(mode: String) {
        MmkvManager.encodeSettings(AppConfig.PREF_UI_MODE_NIGHT, mode)
        _themeMode.value = mode
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_DYNAMIC_COLOR, enabled)
        _dynamicColorEnabled.value = enabled
    }

    fun setPalette(palette: String) {
        val value = if (palette in com.v2ray.ang.ui.bento.ZedBentoPalettes.IDS) palette else DEFAULT_PALETTE
        MmkvManager.encodeSettings(AppConfig.PREF_BENTO_PALETTE, value)
        _palette.value = value
    }

    fun setAmoled(enabled: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_BENTO_AMOLED, enabled)
        _amoled.value = enabled
    }

    fun refresh() {
        _themeMode.value =
            MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, DEFAULT_THEME_MODE) ?: DEFAULT_THEME_MODE
        _dynamicColorEnabled.value =
            MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)
        _palette.value =
            MmkvManager.decodeSettingsString(AppConfig.PREF_BENTO_PALETTE, DEFAULT_PALETTE) ?: DEFAULT_PALETTE
        _amoled.value =
            MmkvManager.decodeSettingsBool(AppConfig.PREF_BENTO_AMOLED, false)
        _design.value = com.v2ray.ang.ui.bento.BentoDesigns.normalize(
            MmkvManager.decodeSettingsString(AppConfig.PREF_BENTO_DESIGN, com.v2ray.ang.ui.bento.BentoDesigns.BENTO)
        )
    }
}

@Composable
fun resolveDarkTheme(): Boolean {
    val mode by ThemeManager.themeMode.collectAsState()
    return when (mode) {
        "1" -> false
        "2" -> true
        else -> isSystemInDarkTheme()
    }
}

val LocalDarkTheme = compositionLocalOf { false }

@Composable
fun AppTheme(
    darkTheme: Boolean = resolveDarkTheme(),
    content: @Composable () -> Unit
) {
    val dynamicColor by ThemeManager.dynamicColorEnabled.collectAsState()
    val palette by ThemeManager.palette.collectAsState()
    val amoled by ThemeManager.amoled.collectAsState()
    val design by ThemeManager.design.collectAsState()
    val context = LocalContext.current
    val dynamicScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }
    val effectiveDark = if (design == com.v2ray.ang.ui.bento.BentoDesigns.NOIR) true else darkTheme
    val bentoColors = remember(effectiveDark, dynamicScheme?.primary, palette, amoled, design) {
        com.v2ray.ang.ui.bento.BentoDesignState.design = design
        com.v2ray.ang.ui.bento.BentoDesigns.colors(
            design = design,
            palette = palette,
            dark = effectiveDark,
            seed = dynamicScheme?.primary ?: Color(0xFF7C5CFF),
            amoled = amoled,
        )
    }
    val reduceMotion = rememberReduceMotion()
    val colorScheme = bentoColorScheme(bentoColors)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !effectiveDark
                isAppearanceLightNavigationBars = !effectiveDark
            }
        }
    }

    CompositionLocalProvider(
        LocalDarkTheme provides effectiveDark,
        LocalBentoStyle provides BentoStyle(bentoColors, reduceMotion),
        LocalAppNotification provides AppNotificationManager
    ) {
        val backgroundModifier = Modifier
            .fillMaxSize()
            .then(
                if (design == com.v2ray.ang.ui.bento.BentoDesigns.GLASS ||
                    design == com.v2ray.ang.ui.bento.BentoDesigns.NOIR
                ) {
                    Modifier.drawBehind {
                        val kit = com.v2ray.ang.ui.bento.ZedDesignKit
                        if (design == com.v2ray.ang.ui.bento.BentoDesigns.GLASS) {
                            with(kit) { drawGlassWallpaper(effectiveDark) }
                        } else {
                            with(kit) { drawNoirGlow(bentoColors.lime, effectiveDark) }
                        }
                    }
                } else {
                    Modifier
                }
            )
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CatTypography,
            shapes = CatShapes
        ) {
            Box(modifier = backgroundModifier) {
                AppNotificationBridge()
                content()
            }
        }
    }
}

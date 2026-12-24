package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class LiquidGlassPalette(
    val isDark: Boolean,
    val canvasBase: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassFillStrongTop: Color,
    val glassFillStrongBottom: Color,
    val rimTop: Color,
    val rimBottom: Color,
    val specularGleam: Color,
    val hairline: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val accentGlow: Color,
    val shadowColor: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val pillActiveStart: Color,
    val pillActiveEnd: Color
)

val DarkGlassPalette = LiquidGlassPalette(
    isDark = true,
    canvasBase = ObsidianCanvas,
    orbPrimary = Color(0xFF0C5872),
    orbSecondary = Color(0xFF6B183B),
    orbTertiary = Color(0xFF1F3275),
    glassFillTop = Color(0x36FFFFFF),
    glassFillBottom = Color(0x16111B2E),
    glassFillStrongTop = Color(0x52212E48),
    glassFillStrongBottom = Color(0xCC0C1424),
    rimTop = Color(0x80FFFFFF),
    rimBottom = Color(0x3822D3EE),
    specularGleam = Color(0x38FFFFFF),
    hairline = Color(0x28FFFFFF),
    accentPrimary = EchoCoral,
    accentSecondary = EchoCyan,
    accentGlow = Color(0x5522D3EE),
    shadowColor = Color(0x88000000),
    textPrimary = InkOnDark,
    textMuted = InkOnDarkMuted,
    pillActiveStart = Color(0x5522D3EE),
    pillActiveEnd = Color(0x55FF3B5C)
)

val LightGlassPalette = LiquidGlassPalette(
    isDark = false,
    canvasBase = PorcelainCanvas,
    orbPrimary = Color(0xFF9BE7FF),
    orbSecondary = Color(0xFFFFC5D6),
    orbTertiary = Color(0xFFC9C4FF),
    glassFillTop = Color(0xCEFFFFFF),
    glassFillBottom = Color(0x88E5EFFB),
    glassFillStrongTop = Color(0xEBFFFFFF),
    glassFillStrongBottom = Color(0xD8E8F1FC),
    rimTop = Color(0xF5FFFFFF),
    rimBottom = Color(0x550891B2),
    specularGleam = Color(0x99FFFFFF),
    hairline = Color(0x240B1222),
    accentPrimary = EchoCoralLight,
    accentSecondary = EchoCyanLight,
    accentGlow = Color(0x350891B2),
    shadowColor = Color(0x260E1F3A),
    textPrimary = InkOnLight,
    textMuted = InkOnLightMuted,
    pillActiveStart = Color(0x450891B2),
    pillActiveEnd = Color(0x40E11D48)
)

val LocalLiquidGlass = staticCompositionLocalOf { DarkGlassPalette }

private val DarkColorScheme = darkColorScheme(
    primary = EchoCyan,
    onPrimary = ObsidianCanvas,
    primaryContainer = Color(0xFF0A3949),
    onPrimaryContainer = Color(0xFFA5F3FC),
    secondary = EchoCoral,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF4A1024),
    onSecondaryContainer = Color(0xFFFFD8DF),
    tertiary = EchoViolet,
    onTertiary = Color.White,
    background = ObsidianCanvas,
    onBackground = InkOnDark,
    surface = MidnightDepth,
    onSurface = InkOnDark,
    surfaceVariant = GlassTintDark,
    onSurfaceVariant = InkOnDarkMuted,
    outline = Color(0x38FFFFFF),
    outlineVariant = Color(0x22FFFFFF)
)

private val LightColorScheme = lightColorScheme(
    primary = EchoCyanLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFFAFE),
    onPrimaryContainer = Color(0xFF083344),
    secondary = EchoCoralLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE4E6),
    onSecondaryContainer = Color(0xFF4C0519),
    tertiary = EchoAzureLight,
    onTertiary = Color.White,
    background = PorcelainCanvas,
    onBackground = InkOnLight,
    surface = FrostMist,
    onSurface = InkOnLight,
    surfaceVariant = GlassTintLight,
    onSurfaceVariant = InkOnLightMuted,
    outline = Color(0x2E0B1222),
    outlineVariant = Color(0x180B1222)
)

private val EchotuberShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun EchotuberTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val glassPalette = if (darkTheme) DarkGlassPalette else LightGlassPalette
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalLiquidGlass provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EchotuberTypography,
            shapes = EchotuberShapes,
            content = content
        )
    }
}

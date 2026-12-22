package com.pulseroutines.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pulseroutines.app.domain.model.ThemeMode

data class GlassPalette(
    val isDark: Boolean,
    val canvas: Color,
    val canvasOrbA: Color,
    val canvasOrbB: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val inkTileBg: Color,
    val inkTileFg: Color,
    val coralBg: Color,
    val coralFg: Color,
    val warmCreamBg: Color,
    val warmCreamFg: Color,
    val navPillBg: Color,
    val navActiveBg: Color,
    val navActiveFg: Color,
    val navInactiveFg: Color,
    val subtleDivider: Color
)

private val LightGlassPalette = GlassPalette(
    isDark = false,
    canvas = Color(0xFFEEEEEC),
    canvasOrbA = Color(0x33F26649),
    canvasOrbB = Color(0x28FFFFFF),
    glassSurface = Color(0xCCFFFFFF),
    glassBorder = Color(0xFFE6E6E2),
    inkTileBg = Color(0xFF121214),
    inkTileFg = Color(0xFFFFFFFF),
    coralBg = Color(0xFFF26649),
    coralFg = Color(0xFFFFFFFF),
    warmCreamBg = Color(0xFFF7ECE6),
    warmCreamFg = Color(0xFF1B1918),
    navPillBg = Color(0xFF141416),
    navActiveBg = Color(0xFFFFFFFF),
    navActiveFg = Color(0xFF121214),
    navInactiveFg = Color(0xFFA3A3AA),
    subtleDivider = Color(0xFFE2E2DD)
)

private val DarkGlassPalette = GlassPalette(
    isDark = true,
    canvas = Color(0xFF000000),
    canvasOrbA = Color(0x2AFF7052),
    canvasOrbB = Color(0x18FFFFFF),
    glassSurface = Color(0xCC17171A),
    glassBorder = Color(0xFF2E2E33),
    inkTileBg = Color(0xFFF2F2EE),
    inkTileFg = Color(0xFF111113),
    coralBg = Color(0xFFFF6E50),
    coralFg = Color(0xFF120704),
    warmCreamBg = Color(0xFF241B18),
    warmCreamFg = Color(0xFFF5ECE7),
    navPillBg = Color(0xEE18181B),
    navActiveBg = Color(0xFFFFFFFF),
    navActiveFg = Color(0xFF111113),
    navInactiveFg = Color(0xFF8E8E96),
    subtleDivider = Color(0xFF2A2A2F)
)

val LocalGlassPalette = staticCompositionLocalOf { LightGlassPalette }

private val LightScheme = lightColorScheme(
    primary = Color(0xFFF26649),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFDE6E0),
    onPrimaryContainer = Color(0xFF7D2411),
    secondary = Color(0xFF121214),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFEEEEEC),
    onBackground = Color(0xFF121214),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF121214),
    surfaceVariant = Color(0xFFE5E5E0),
    onSurfaceVariant = Color(0xFF66666E),
    outline = Color(0xFFDDDDD8),
    error = Color(0xFFDC2626),
    errorContainer = Color(0xFFFEE2E2)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFFF6E50),
    onPrimary = Color(0xFF140705),
    primaryContainer = Color(0xFF3B1B14),
    onPrimaryContainer = Color(0xFFFFD8CE),
    secondary = Color(0xFFF2F2EE),
    onSecondary = Color(0xFF121214),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F3),
    surface = Color(0xFF17171A),
    onSurface = Color(0xFFF5F5F3),
    surfaceVariant = Color(0xFF242429),
    onSurfaceVariant = Color(0xFFA0A0AA),
    outline = Color(0xFF2E2E33),
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF3A1616)
)

private val EditorialTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 54.sp,
        lineHeight = 58.sp,
        letterSpacing = (-2.0).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun PulseRoutinesTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val glass = if (useDark) DarkGlassPalette else LightGlassPalette
    CompositionLocalProvider(LocalGlassPalette provides glass) {
        MaterialTheme(
            colorScheme = if (useDark) DarkScheme else LightScheme,
            typography = EditorialTypography,
            content = content
        )
    }
}

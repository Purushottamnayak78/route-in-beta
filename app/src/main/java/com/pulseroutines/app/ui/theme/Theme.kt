package com.pulseroutines.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulseroutines.app.domain.model.CardCornerStyle
import com.pulseroutines.app.domain.model.LightPreset
import com.pulseroutines.app.domain.model.LightRenderStyle
import com.pulseroutines.app.domain.model.ThemeMode

data class GlassPalette(
    val isDark: Boolean,
    val isPureBlack: Boolean,
    val canvas: Color,
    val canvasOrbA: Color,
    val canvasOrbB: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorder: Color,
    val inkTileBg: Color,
    val inkTileFg: Color,
    val coralBg: Color,
    val coralFg: Color,
    val accentSecondary: Color,
    val accentBrush: Brush,
    val warmCreamBg: Color,
    val warmCreamFg: Color,
    val navPillBg: Color,
    val navActiveBg: Color,
    val navActiveFg: Color,
    val navInactiveFg: Color,
    val subtleDivider: Color,
    val cardRadius: Dp,
    val lightStyle: LightRenderStyle,
    val glowIntensity: Float,
    val badgeBlue: Color,
    val isMono: Boolean = false
)

private fun buildGlassPalette(
    themeMode: ThemeMode,
    systemDark: Boolean,
    lightPreset: LightPreset,
    lightStyle: LightRenderStyle,
    cardCornerStyle: CardCornerStyle,
    glowIntensity: Float
): GlassPalette {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.BLACK -> true
    }
    val isBlack = themeMode == ThemeMode.BLACK || (themeMode == ThemeMode.SYSTEM && systemDark)
    val isMono = lightPreset == LightPreset.MONO
    val accent = Color(lightPreset.primaryHex)
    val accent2 = Color(lightPreset.secondaryHex)
    val accentFg = if (isMono || lightPreset == LightPreset.AMBER) Color(0xFF101012) else Color.White
    val glow = glowIntensity.coerceIn(0f, 1f)
    val brush = Brush.linearGradient(colors = listOf(accent, accent2))
    val radius = cardCornerStyle.radiusDp.dp

    return if (!isDark) {
        GlassPalette(
            isDark = false,
            isPureBlack = false,
            canvas = Color(0xFFF2F2F0),
            canvasOrbA = accent.copy(alpha = 0.22f * glow),
            canvasOrbB = accent2.copy(alpha = 0.16f * glow),
            glassSurface = Color(0xE0FFFFFF),
            glassSurfaceElevated = Color(0xF5FFFFFF),
            glassBorder = Color(0x18000000),
            inkTileBg = Color(0xFF141416),
            inkTileFg = Color(0xFFFFFFFF),
            coralBg = accent,
            coralFg = accentFg,
            accentSecondary = accent2,
            accentBrush = brush,
            warmCreamBg = Color(0xFFECEAE6),
            warmCreamFg = Color(0xFF18181A),
            navPillBg = Color(0xEA161618),
            navActiveBg = Color(0xFFFFFFFF),
            navActiveFg = Color(0xFF121214),
            navInactiveFg = Color(0xFFA0A0A8),
            subtleDivider = Color(0x14000000),
            cardRadius = radius,
            lightStyle = lightStyle,
            glowIntensity = glow,
            badgeBlue = Color(0xFF2563EB),
            isMono = isMono
        )
    } else if (isBlack) {
        GlassPalette(
            isDark = true,
            isPureBlack = true,
            canvas = Color(0xFF000000),
            canvasOrbA = accent.copy(alpha = 0.22f * glow),
            canvasOrbB = accent2.copy(alpha = 0.14f * glow),
            glassSurface = Color(0xB8181718),
            glassSurfaceElevated = Color(0xD8222123),
            glassBorder = Color(0x28FFFFFF),
            inkTileBg = Color(0xFFF4F4F2),
            inkTileFg = Color(0xFF0D0D0E),
            coralBg = accent,
            coralFg = accentFg,
            accentSecondary = accent2,
            accentBrush = brush,
            warmCreamBg = Color(0xFF1E1C1E),
            warmCreamFg = Color(0xFFF4F2F0),
            navPillBg = Color(0xD8141416),
            navActiveBg = Color(0xFFFFFFFF),
            navActiveFg = Color(0xFF0F0F11),
            navInactiveFg = Color(0xFF9A9AA2),
            subtleDivider = Color(0x1FFFFFFF),
            cardRadius = radius,
            lightStyle = lightStyle,
            glowIntensity = glow,
            badgeBlue = Color(0xFF2E6BFF),
            isMono = isMono
        )
    } else {
        GlassPalette(
            isDark = true,
            isPureBlack = false,
            canvas = Color(0xFF101014),
            canvasOrbA = accent.copy(alpha = 0.24f * glow),
            canvasOrbB = accent2.copy(alpha = 0.16f * glow),
            glassSurface = Color(0xC81C1C22),
            glassSurfaceElevated = Color(0xE025252D),
            glassBorder = Color(0x24FFFFFF),
            inkTileBg = Color(0xFFF2F2EE),
            inkTileFg = Color(0xFF111113),
            coralBg = accent,
            coralFg = accentFg,
            accentSecondary = accent2,
            accentBrush = brush,
            warmCreamBg = Color(0xFF23222A),
            warmCreamFg = Color(0xFFF5F3F0),
            navPillBg = Color(0xE01A1A20),
            navActiveBg = Color(0xFFFFFFFF),
            navActiveFg = Color(0xFF111113),
            navInactiveFg = Color(0xFF9696A0),
            subtleDivider = Color(0x1CFFFFFF),
            cardRadius = radius,
            lightStyle = lightStyle,
            glowIntensity = glow,
            badgeBlue = Color(0xFF2E6BFF),
            isMono = isMono
        )
    }
}

val LocalGlassPalette = staticCompositionLocalOf {
    buildGlassPalette(
        themeMode = ThemeMode.BLACK,
        systemDark = true,
        lightPreset = LightPreset.OCEAN,
        lightStyle = LightRenderStyle.SMOOTH,
        cardCornerStyle = CardCornerStyle.BALANCED,
        glowIntensity = 0.72f
    )
}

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
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.7).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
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
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun PulseRoutinesTheme(
    themeMode: ThemeMode = ThemeMode.BLACK,
    lightPreset: LightPreset = LightPreset.OCEAN,
    lightStyle: LightRenderStyle = LightRenderStyle.SMOOTH,
    cardCornerStyle: CardCornerStyle = CardCornerStyle.BALANCED,
    glowIntensity: Float = 0.72f,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val glass = buildGlassPalette(
        themeMode = themeMode,
        systemDark = systemDark,
        lightPreset = lightPreset,
        lightStyle = lightStyle,
        cardCornerStyle = cardCornerStyle,
        glowIntensity = glowIntensity
    )
    val accent = glass.coralBg
    val accentFg = glass.coralFg

    val scheme = if (!glass.isDark) {
        lightColorScheme(
            primary = accent,
            onPrimary = accentFg,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = accent,
            secondary = glass.inkTileBg,
            onSecondary = glass.inkTileFg,
            background = glass.canvas,
            onBackground = Color(0xFF141416),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF141416),
            surfaceVariant = Color(0xFFE7E7E4),
            onSurfaceVariant = Color(0xFF64646D),
            outline = Color(0xFFDADAD5),
            error = Color(0xFFDC2626),
            errorContainer = Color(0xFFFEE2E2)
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = accentFg,
            primaryContainer = accent.copy(alpha = 0.18f),
            onPrimaryContainer = accent.copy(alpha = 0.95f),
            secondary = glass.inkTileBg,
            onSecondary = glass.inkTileFg,
            background = glass.canvas,
            onBackground = Color(0xFFF5F5F7),
            surface = Color(if (glass.isPureBlack) 0xFF131315 else 0xFF1C1C22),
            onSurface = Color(0xFFF5F5F7),
            surfaceVariant = Color(if (glass.isPureBlack) 0xFF222226 else 0xFF282832),
            onSurfaceVariant = Color(0xFF9C9CA6),
            outline = Color(0xFF2E2E35),
            error = Color(0xFFF87171),
            errorContainer = Color(0xFF3A1616)
        )
    }

    CompositionLocalProvider(LocalGlassPalette provides glass) {
        MaterialTheme(
            colorScheme = scheme,
            typography = EditorialTypography,
            content = content
        )
    }
}

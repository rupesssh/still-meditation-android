package com.still.meditation.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.still.meditation.model.AppThemeMode

@Immutable
data class StillColorPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val glowPrimary: Color,
    val glowWarm: Color,
    val surface: Color,
    val surfaceTranslucent: Color,
    val surfaceSoft: Color,
    val surfaceTrack: Color,
    val border: Color,
    val borderStrong: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val primary: Color,
    val primaryInk: Color,
    val primarySoft: Color,
    val accent: Color,
    val orbLayer1: Color,
    val orbLayer2: Color,
    val orbLayer3: Color,
    val orbCore: Color,
    val orbStroke: Color,
    val ringTrack: Color,
    val ringFill: Color,
    val scrim: Color,
    val toggleOff: Color,
    val toggleKnob: Color,
    val toggleKnobActive: Color,
    val badgeBg: Color,
    val danger: Color,
    val dangerBg: Color
)

val MorningLinenPalette = StillColorPalette(
    isDark = false,
    bgTop = Color(0xFFF9F7F2),
    bgMid = Color(0xFFF4F2EC),
    bgBottom = Color(0xFFECEBE3),
    glowPrimary = Color(0x388BA892),
    glowWarm = Color(0x24C4BAA4),
    surface = Color(0xFFFDFCF9),
    surfaceTranslucent = Color(0xE0FDFCF9),
    surfaceSoft = Color(0xFFECF0E9),
    surfaceTrack = Color(0xFFE6EBE2),
    border = Color(0x1621342B),
    borderStrong = Color(0x2421342B),
    ink = Color(0xFF1D2F27),
    inkSecondary = Color(0xFF53645B),
    inkMuted = Color(0xFF7C8B82),
    primary = Color(0xFF2A473C),
    primaryInk = Color(0xFFF8F6F1),
    primarySoft = Color(0x1A2A473C),
    accent = Color(0xFF6E917B),
    orbLayer1 = Color(0x2485A28B),
    orbLayer2 = Color(0x3D85A28B),
    orbLayer3 = Color(0x5C7A9880),
    orbCore = Color(0xFF8AA891),
    orbStroke = Color(0xFF2A473C),
    ringTrack = Color(0x1C2A473C),
    ringFill = Color(0xFF2A473C),
    scrim = Color(0x5717231E),
    toggleOff = Color(0xFFD5DCD3),
    toggleKnob = Color(0xFFFFFFFF),
    toggleKnobActive = Color(0xFFFFFFFF),
    badgeBg = Color(0x122A473C),
    danger = Color(0xFF8D4B43),
    dangerBg = Color(0x178D4B43)
)

val EveningMossPalette = StillColorPalette(
    isDark = true,
    bgTop = Color(0xFF141C19),
    bgMid = Color(0xFF101714),
    bgBottom = Color(0xFF0C1210),
    glowPrimary = Color(0x2980A68E),
    glowWarm = Color(0x12B2A484),
    surface = Color(0xFF1A2420),
    surfaceTranslucent = Color(0xE61A2420),
    surfaceSoft = Color(0xFF222F2A),
    surfaceTrack = Color(0xFF1F2B26),
    border = Color(0x17E2ECE5),
    borderStrong = Color(0x26E2ECE5),
    ink = Color(0xFFEEF2EC),
    inkSecondary = Color(0xFFA9B8AF),
    inkMuted = Color(0xFF76887D),
    primary = Color(0xFFC2D5C4),
    primaryInk = Color(0xFF121C18),
    primarySoft = Color(0x1FC2D5C4),
    accent = Color(0xFF8FB29C),
    orbLayer1 = Color(0x1491B29C),
    orbLayer2 = Color(0x2491B29C),
    orbLayer3 = Color(0x3891B29C),
    orbCore = Color(0xFF6E8F7B),
    orbStroke = Color(0xFFE8EFE9),
    ringTrack = Color(0x1FE2ECE5),
    ringFill = Color(0xFFC2D5C4),
    scrim = Color(0x8F040806),
    toggleOff = Color(0xFF303F39),
    toggleKnob = Color(0xFFF2F5F0),
    toggleKnobActive = Color(0xFF121C18),
    badgeBg = Color(0x1AC2D5C4),
    danger = Color(0xFFDF958C),
    dangerBg = Color(0x1FDF958C)
)

val LocalStillColors = staticCompositionLocalOf { MorningLinenPalette }

object StillTheme {
    val colors: StillColorPalette
        @Composable get() = LocalStillColors.current
}

private val StillTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 58.sp,
        lineHeight = 60.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 26.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 21.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.6.sp
    )
)

@Composable
fun StillMeditationTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit
) {
    val palette = if (themeMode == AppThemeMode.EVENING_MOSS) {
        EveningMossPalette
    } else {
        MorningLinenPalette
    }

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.primaryInk,
            background = palette.bgMid,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceSoft,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.borderStrong
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.primaryInk,
            background = palette.bgMid,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceSoft,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.borderStrong
        )
    }

    CompositionLocalProvider(LocalStillColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StillTypography,
            content = content
        )
    }
}

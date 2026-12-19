package com.example.fixlag.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class FixLagColors(
    val isDark: Boolean,
    val bg: Color,
    val bgTop: Color,
    val card: Color,
    val cardElevated: Color,
    val nav: Color,
    val navBorder: Color,
    val navActive: Color,
    val navInactive: Color,
    val border: Color,
    val borderBright: Color,
    val selectorBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val iconTint: Color,
    val chevron: Color,
    val toggleOffTrack: Color,
    val toggleOnTrack: Color,
    val pingColor: Color,
    val jitterColor: Color,
    val lossColor: Color,
    val premiumStart: Color,
    val premiumMid: Color,
    val premiumEnd: Color,
    val premiumBorder: Color,
    val shadowAmbient: Color,
    val shadowSpot: Color
)

private val DarkPalette = FixLagColors(
    isDark = true,
    bg = ObsidianBg,
    bgTop = MidnightTop,
    card = MidnightCard,
    cardElevated = MidnightCardElevated,
    nav = MidnightNav,
    navBorder = SelectorBorderDark,
    navActive = NavActiveDark,
    navInactive = NavInactivePurple,
    border = MidnightBorder,
    borderBright = MidnightBorderBright,
    selectorBorder = SelectorBorderDark,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
    accent = NeonCyan,
    iconTint = NeonCyanGlow,
    chevron = NeonCyanGlow,
    toggleOffTrack = Color(0xFF2A2340),
    toggleOnTrack = Color(0xFF8B3DFF),
    pingColor = PingGreen,
    jitterColor = JitterCyan,
    lossColor = PacketLossOrange,
    premiumStart = Color(0xFF20133C),
    premiumMid = Color(0xFF151029),
    premiumEnd = Color(0xFF12101E),
    premiumBorder = Color(0xFF8B3DFF),
    shadowAmbient = Color(0xFF8B3DFF),
    shadowSpot = Color(0xFF4B2A8F)
)

private val LightPalette = FixLagColors(
    isDark = false,
    bg = LightBg,
    bgTop = Color(0xFFEDE4FF),
    card = LightCard,
    cardElevated = Color(0xFFF3EEFF),
    nav = Color(0xFFFFFFFF),
    navBorder = LightBorder,
    navActive = Color(0xFF8B3DFF),
    navInactive = NavInactivePurple,
    border = LightBorder,
    borderBright = Color(0xFFB57CFF),
    selectorBorder = LightBorder,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextSecondary,
    accent = Color(0xFF8B3DFF),
    iconTint = Color(0xFF8B3DFF),
    chevron = Color(0xFF8B3DFF),
    toggleOffTrack = Color(0xFFD9CCFF),
    toggleOnTrack = Color(0xFF8B3DFF),
    pingColor = PingGreenLight,
    jitterColor = JitterCyanLight,
    lossColor = PacketLossOrangeLight,
    premiumStart = LightPremiumStart,
    premiumMid = Color(0xFFF7F2FF),
    premiumEnd = Color(0xFFFFFFFF),
    premiumBorder = LightPremiumBorder,
    shadowAmbient = Color(0xFF8B3DFF).copy(alpha = 0.25f),
    shadowSpot = Color(0xFF8B3DFF).copy(alpha = 0.18f)
)

val LocalFixLagColors = staticCompositionLocalOf { DarkPalette }

private val FixLagDarkScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color.White,
    primaryContainer = MidnightCardElevated,
    onPrimaryContainer = TextPrimary,
    secondary = NeonCyanGlow,
    onSecondary = ObsidianBg,
    secondaryContainer = PingGreenBg,
    onSecondaryContainer = PingGreen,
    tertiary = GoldAccent,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = MidnightCard,
    onSurface = TextPrimary,
    surfaceVariant = MidnightCardElevated,
    onSurfaceVariant = TextSecondary,
    outline = MidnightBorder,
    outlineVariant = MidnightBorderBright,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedBg,
    onErrorContainer = DangerRed
)

private val FixLagLightScheme = lightColorScheme(
    primary = Color(0xFF8B3DFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE4FF),
    onPrimaryContainer = LightTextPrimary,
    secondary = Color(0xFFB57CFF),
    onSecondary = LightTextPrimary,
    secondaryContainer = Color(0xFFE6F8E6),
    onSecondaryContainer = Color(0xFF147A14),
    tertiary = GoldAccent,
    onTertiary = LightTextPrimary,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightCard,
    onSurface = LightTextPrimary,
    surfaceVariant = Color(0xFFF0EBFF),
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = Color(0xFFB57CFF),
    error = DangerRed,
    onError = Color.White
)

@Composable
fun FixLagTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(LocalFixLagColors provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) FixLagDarkScheme else FixLagLightScheme,
            typography = FixLagTypography,
            shapes = FixLagShapes,
            content = content
        )
    }
}

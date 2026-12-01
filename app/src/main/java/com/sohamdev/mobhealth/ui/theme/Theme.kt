package com.sohamdev.mobhealth.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object MobHealthColors {
    val DeepBlack = Color(0xFF090B10)
    val GraphiteCard = Color(0xFF151922)
    val GraphiteElevated = Color(0xFF1D2330)
    val CyanAccent = Color(0xFF25D9E6)
    val CyanMuted = Color(0xFF159AA5)
    val TextPrimaryDark = Color(0xFFF1F5F9)
    val TextSecondaryDark = Color(0xFF94A3B8)
    val BorderDark = Color(0xFF232A38)

    val LightBg = Color(0xFFF4F6FA)
    val LightCard = Color(0xFFFFFFFF)
    val LightElevated = Color(0xFFE9EEF5)
    val CyanLightPrimary = Color(0xFF008B99)
    val TextPrimaryLight = Color(0xFF0F172A)
    val TextSecondaryLight = Color(0xFF475569)
    val BorderLight = Color(0xFFE2E8F0)

    val OptimalGreen = Color(0xFF22C55E)
    val AttentionAmber = Color(0xFFF59E0B)
    val WarningRed = Color(0xFFEF4444)
}

private val DarkColorScheme = darkColorScheme(
    primary = MobHealthColors.CyanAccent,
    onPrimary = MobHealthColors.DeepBlack,
    primaryContainer = MobHealthColors.CyanMuted.copy(alpha = 0.22f),
    onPrimaryContainer = MobHealthColors.CyanAccent,
    secondary = MobHealthColors.CyanMuted,
    onSecondary = MobHealthColors.DeepBlack,
    background = MobHealthColors.DeepBlack,
    onBackground = MobHealthColors.TextPrimaryDark,
    surface = MobHealthColors.GraphiteCard,
    onSurface = MobHealthColors.TextPrimaryDark,
    surfaceVariant = MobHealthColors.GraphiteElevated,
    onSurfaceVariant = MobHealthColors.TextSecondaryDark,
    outline = MobHealthColors.BorderDark,
    error = MobHealthColors.WarningRed,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = MobHealthColors.CyanLightPrimary,
    onPrimary = Color.White,
    primaryContainer = MobHealthColors.CyanAccent.copy(alpha = 0.16f),
    onPrimaryContainer = MobHealthColors.CyanLightPrimary,
    secondary = MobHealthColors.CyanMuted,
    onSecondary = Color.White,
    background = MobHealthColors.LightBg,
    onBackground = MobHealthColors.TextPrimaryLight,
    surface = MobHealthColors.LightCard,
    onSurface = MobHealthColors.TextPrimaryLight,
    surfaceVariant = MobHealthColors.LightElevated,
    onSurfaceVariant = MobHealthColors.TextSecondaryLight,
    outline = MobHealthColors.BorderLight,
    error = MobHealthColors.WarningRed,
    onError = Color.White
)

private val MobHealthTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun MobHealthTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colors,
        typography = MobHealthTypography,
        content = content
    )
}


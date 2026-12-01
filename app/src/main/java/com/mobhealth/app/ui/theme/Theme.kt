package com.mobhealth.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class MobHealthExtraColors(
    val cardBorder: Color,
    val surfaceElevated: Color,
    val textSecondary: Color,
    val accent: Color,
    val good: Color,
    val warning: Color,
    val critical: Color,
    val info: Color
)

val LocalMobHealthColors = staticCompositionLocalOf {
    MobHealthExtraColors(
        cardBorder = DarkBorder,
        surfaceElevated = DarkSurfaceElevated,
        textSecondary = DarkTextSecondary,
        accent = CyanAccent,
        good = StatusGood,
        warning = StatusWarning,
        critical = StatusCritical,
        info = StatusInfo
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = DarkBackground,
    secondary = StatusInfo,
    onSecondary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    error = StatusCritical,
    onError = DarkTextPrimary
)

private val LightColorScheme = lightColorScheme(
    primary = CyanAccentDark,
    onPrimary = Color.White,
    secondary = StatusInfo,
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    error = StatusCritical,
    onError = Color.White
)

@Composable
fun MobHealthTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) {
        MobHealthExtraColors(
            cardBorder = DarkBorder,
            surfaceElevated = DarkSurfaceElevated,
            textSecondary = DarkTextSecondary,
            accent = CyanAccent,
            good = StatusGood,
            warning = StatusWarning,
            critical = StatusCritical,
            info = StatusInfo
        )
    } else {
        MobHealthExtraColors(
            cardBorder = LightBorder,
            surfaceElevated = LightSurfaceElevated,
            textSecondary = LightTextSecondary,
            accent = CyanAccentDark,
            good = Color(0xFF0E9F6E),
            warning = Color(0xFFD97706),
            critical = Color(0xFFDC2626),
            info = Color(0xFF2563EB)
        )
    }

    CompositionLocalProvider(LocalMobHealthColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MobHealthTypography,
            content = content
        )
    }
}

package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.preferences.ThemeMode

data class HayaExtendedColors(
    val goldAccent: Color,
    val goldSoft: Color,
    val goldContainer: Color,
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val errorBg: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val cardBorder: Color,
    val isDark: Boolean
)

val LightExtendedColors = HayaExtendedColors(
    goldAccent = GoldBurnished,
    goldSoft = GoldSoft,
    goldContainer = Color(0xFFF8F1DF),
    success = StatusSuccess,
    successBg = StatusSuccessBg,
    warning = StatusWarning,
    warningBg = StatusWarningBg,
    errorBg = StatusErrorBg,
    heroStart = EmeraldDeep,
    heroEnd = EmeraldMedium,
    cardBorder = WarmSand,
    isDark = false
)

val DarkExtendedColors = HayaExtendedColors(
    goldAccent = GoldLuminous,
    goldSoft = Color(0xFF43371B),
    goldContainer = Color(0xFF282214),
    success = Color(0xFF55C992),
    successBg = StatusSuccessDarkBg,
    warning = Color(0xFFE7B658),
    warningBg = StatusWarningDarkBg,
    errorBg = StatusErrorDarkBg,
    heroStart = EmeraldDeep,
    heroEnd = Color(0xFF0E4536),
    cardBorder = DarkOutline,
    isDark = true
)

val LocalHayaColors = staticCompositionLocalOf { LightExtendedColors }

private val HayaLightColorScheme = lightColorScheme(
    primary = EmeraldForest,
    onPrimary = WarmAlabaster,
    primaryContainer = SageMist,
    onPrimaryContainer = EmeraldDeep,
    secondary = GoldBurnished,
    onSecondary = TextInk,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = GoldMuted,
    tertiary = EmeraldSoft,
    onTertiary = Color.White,
    background = WarmAlabaster,
    onBackground = TextInk,
    surface = SoftCreamCard,
    onSurface = TextInk,
    surfaceVariant = SoftCreamTinted,
    onSurfaceVariant = TextInkMuted,
    outline = SageOutline,
    outlineVariant = WarmSand,
    error = StatusError,
    onError = Color.White,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusError
)

private val HayaDarkColorScheme = darkColorScheme(
    primary = GoldLuminous,
    onPrimary = EmeraldNight,
    primaryContainer = EmeraldDarkElevated,
    onPrimaryContainer = TextIvory,
    secondary = EmeraldSoft,
    onSecondary = TextIvory,
    secondaryContainer = Color(0xFF262013),
    onSecondaryContainer = GoldLuminous,
    tertiary = GoldBurnished,
    onTertiary = EmeraldNight,
    background = EmeraldNight,
    onBackground = TextIvory,
    surface = EmeraldDarkSurface,
    onSurface = TextIvory,
    surfaceVariant = EmeraldDarkCard,
    onSurfaceVariant = TextIvoryMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1E3E33),
    error = Color(0xFFE7867E),
    onError = EmeraldNight,
    errorContainer = StatusErrorDarkBg,
    onErrorContainer = Color(0xFFF7C3BE)
)

object HayaThemeTokens {
    val extended: HayaExtendedColors
        @Composable get() = LocalHayaColors.current
}

@Composable
fun HayaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) HayaDarkColorScheme else HayaLightColorScheme
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalHayaColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HayaTypography,
            shapes = HayaShapes,
            content = content
        )
    }
}

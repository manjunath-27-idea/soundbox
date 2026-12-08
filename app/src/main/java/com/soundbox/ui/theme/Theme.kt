package com.soundbox.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val DarkSoundboxScheme = darkColorScheme(
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextOnSurface,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkCardElevated,
    surfaceContainerHighest = DarkCardElevated,
    outlineVariant = DarkDivider,
    primary = Emerald,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = DarkTextPrimary,
    secondary = Amber,
    onSecondary = Color.White,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = Color(0xFF6366F1),
    onTertiary = Color.White,
    surfaceTint = Emerald,
    error = ErrorRed,
    onError = Color.White,
    inverseSurface = Color(0xFFE4E7EB),
    inverseOnSurface = Color(0xFF090A0F)
)

val LightSoundboxScheme = lightColorScheme(
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightCard,
    onSurface = LightTextPrimary,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFCBD5E1),
    outlineVariant = LightDivider,
    primary = Emerald,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF065F46),
    secondary = Amber,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFDE68A),
    onSecondaryContainer = Color(0xFF713F12),
    tertiary = Color(0xFF6366F1),
    onTertiary = Color.White,
    surfaceTint = Emerald,
    error = ErrorRed,
    onError = Color.White,
    inverseSurface = Color(0xFF0F172A),
    inverseOnSurface = Color(0xFFFAFAFA)
)

@Composable
fun SoundboxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkSoundboxScheme else LightSoundboxScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SoundboxTypography,
        content = content
    )
}

@Composable
fun soundboxBackgroundColor(): Color = MaterialTheme.colorScheme.background

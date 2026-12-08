package com.soundbox.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.soundbox.prefs.SettingsStore

val DarkSoundboxScheme = darkColorScheme(
    background = DarkBackground,
    surface = DarkSurface,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkCardElevated,
    surfaceContainerHighest = DarkCardElevated,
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
    inverseOnSurface = Color(0xFF090A0F),
    surfaceDisabled = Color(0xFF1F2430),
    onSurfaceDisabled = Color(0xFF5B6270)
)

val LightSoundboxScheme = lightColorScheme(
    background = LightBackground,
    surface = LightCard,
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFCBD5E1),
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
    inverseOnSurface = Color(0xFFFAFAFA),
    surfaceDisabled = Color(0xFFF1F5F9),
    onSurfaceDisabled = Color(0xFF94A3B8)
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
    SideEffect {
        // Keep the status bar translucent / content-edge-to-edge on dark theme.
    }
}

@Composable
fun soundboxBackgroundColor() =
    if (MaterialTheme.colorScheme.isDark) DarkBackground else LightBackground

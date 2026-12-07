package edu.ucb.ds.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class PlaySwapColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val surfaceMuted: Color,
    val outlineVariant: Color,
    val error: Color,
    val onError: Color,
    val starGold: Color,
    val isDark: Boolean
)

internal val PlaySwapDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF8B5CF6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF5B21B6),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFF00D9A6),
    onSecondary = Color(0xFF000000),
    background = Color(0xFF0B0B0F),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF121218),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF282834),
    onSurfaceVariant = Color(0xFFA3A3C2),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF)
)

internal val PlaySwapLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF693AC2),
    secondary = Color(0xFF00785D),
    onSecondary = Color.White,
    background = Color(0xFFFAF9FC),
    onBackground = Color(0xFF16151C),
    surface = Color.White,
    onSurface = Color(0xFF16151C),
    surfaceVariant = Color(0xFFF0EDF5),
    onSurfaceVariant = Color(0xFF514D60),
    outlineVariant = Color(0xFFCBC6D5)
)

val PlaySwapDarkColors = PlaySwapColors(
    primary = PlaySwapDarkColorScheme.primary,
    onPrimary = PlaySwapDarkColorScheme.onPrimary,
    primaryContainer = PlaySwapDarkColorScheme.primaryContainer,
    onPrimaryContainer = PlaySwapDarkColorScheme.onPrimaryContainer,
    secondary = PlaySwapDarkColorScheme.secondary,
    onSecondary = PlaySwapDarkColorScheme.onSecondary,
    background = PlaySwapDarkColorScheme.background,
    onBackground = PlaySwapDarkColorScheme.onBackground,
    surface = PlaySwapDarkColorScheme.surface,
    onSurface = PlaySwapDarkColorScheme.onSurface,
    surfaceVariant = PlaySwapDarkColorScheme.surfaceVariant,
    onSurfaceVariant = PlaySwapDarkColorScheme.onSurfaceVariant,
    surfaceMuted = Color(0xFF181818),
    outlineVariant = PlaySwapDarkColorScheme.outlineVariant,
    error = PlaySwapDarkColorScheme.error,
    onError = PlaySwapDarkColorScheme.onError,
    starGold = Color(0xFFFFD700),
    isDark = true
)

val PlaySwapLightColors = PlaySwapColors(
    primary = PlaySwapLightColorScheme.primary,
    onPrimary = PlaySwapLightColorScheme.onPrimary,
    primaryContainer = PlaySwapLightColorScheme.primaryContainer,
    onPrimaryContainer = PlaySwapLightColorScheme.onPrimaryContainer,
    secondary = PlaySwapLightColorScheme.secondary,
    onSecondary = PlaySwapLightColorScheme.onSecondary,
    background = PlaySwapLightColorScheme.background,
    onBackground = PlaySwapLightColorScheme.onBackground,
    surface = PlaySwapLightColorScheme.surface,
    onSurface = PlaySwapLightColorScheme.onSurface,
    surfaceVariant = PlaySwapLightColorScheme.surfaceVariant,
    onSurfaceVariant = PlaySwapLightColorScheme.onSurfaceVariant,
    surfaceMuted = PlaySwapLightColorScheme.surfaceVariant,
    outlineVariant = PlaySwapLightColorScheme.outlineVariant,
    error = PlaySwapLightColorScheme.error,
    onError = PlaySwapLightColorScheme.onError,
    starGold = Color(0xFFFFD700),
    isDark = false
)

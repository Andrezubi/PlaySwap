package edu.ucb.ds.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalPlaySwapColors = staticCompositionLocalOf { PlaySwapDarkColors }
private val LocalPlaySwapTypography = staticCompositionLocalOf { DefaultPlaySwapTypography }
private val LocalPlaySwapSpacing = staticCompositionLocalOf { DefaultPlaySwapSpacing }
private val LocalPlaySwapShapes = staticCompositionLocalOf { DefaultPlaySwapShapes }

object PlaySwapDsTheme {
    val colors: PlaySwapColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPlaySwapColors.current

    val typography: PlaySwapTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalPlaySwapTypography.current

    val spacing: PlaySwapSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalPlaySwapSpacing.current

    val shapes: PlaySwapShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalPlaySwapShapes.current
}

@Composable
fun PlaySwapDsTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val materialColors = if (dark) PlaySwapDarkColorScheme else PlaySwapLightColorScheme
    val dsColors = if (dark) PlaySwapDarkColors else PlaySwapLightColors
    CompositionLocalProvider(
        LocalPlaySwapColors provides dsColors,
        LocalPlaySwapTypography provides DefaultPlaySwapTypography,
        LocalPlaySwapSpacing provides DefaultPlaySwapSpacing,
        LocalPlaySwapShapes provides DefaultPlaySwapShapes
    ) {
        MaterialTheme(colorScheme = materialColors, content = content)
    }
}

package edu.ucb.ds.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class PlaySwapSpacing(
    val small: Dp = 4.dp,
    val medium: Dp = 8.dp,
    val cardInner: Dp = 12.dp,
    val large: Dp = 16.dp,
    val screen: Dp = 20.dp,
    val xLarge: Dp = 24.dp,
    val xxLarge: Dp = 28.dp,
    val xxxLarge: Dp = 32.dp
)

val DefaultPlaySwapSpacing = PlaySwapSpacing()

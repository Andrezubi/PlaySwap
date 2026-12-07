package edu.ucb.ds.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Immutable
data class PlaySwapShapes(
    val badge: Shape = RoundedCornerShape(4.dp),
    val small: Shape = RoundedCornerShape(8.dp),
    val tab: Shape = RoundedCornerShape(10.dp),
    val input: Shape = RoundedCornerShape(12.dp),
    val inputAlt: Shape = RoundedCornerShape(14.dp),
    val card: Shape = RoundedCornerShape(16.dp),
    val cardLarge: Shape = RoundedCornerShape(20.dp),
    val pillMedium: Shape = RoundedCornerShape(24.dp),
    val button: Shape = RoundedCornerShape(26.dp),
    val buttonLarge: Shape = RoundedCornerShape(28.dp)
)

val DefaultPlaySwapShapes = PlaySwapShapes()

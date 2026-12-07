package edu.ucb.ds.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class PlaySwapTypography(
    val display: TextStyle = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Bold),
    val headingLarge: TextStyle = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold),
    val heading: TextStyle = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold),
    val headingMedium: TextStyle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    val titleLarge: TextStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    val titleMedium: TextStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    val titleSmall: TextStyle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold),
    val bodyLarge: TextStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    val body: TextStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    val bodySmall: TextStyle = TextStyle(fontSize = 13.sp),
    val label: TextStyle = TextStyle(fontSize = 12.sp),
    val sectionLabel: TextStyle = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
    ),
    val caption: TextStyle = TextStyle(fontSize = 10.sp)
)

val DefaultPlaySwapTypography = PlaySwapTypography()

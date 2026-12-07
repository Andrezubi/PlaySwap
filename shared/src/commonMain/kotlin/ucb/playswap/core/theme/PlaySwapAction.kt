package ucb.playswap.core.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val ScreenPadding = 20.dp
val ExchangeHeading = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold)

@Composable
fun PlaySwapAction(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(26.dp)
    Button(onClick = onClick, enabled = enabled, shape = shape,
        modifier = modifier.fillMaxWidth().height(52.dp).clip(shape)
            .background(Brush.horizontalGradient(listOf(colors.secondary, colors.primary))),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)) {
        Text(label, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

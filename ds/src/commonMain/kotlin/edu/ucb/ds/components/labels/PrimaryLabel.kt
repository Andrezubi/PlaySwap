package edu.ucb.ds.components.labels

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.ucb.ds.icons.GamePadIcon
import edu.ucb.ds.theme.PlaySwapDsTheme

@Composable
fun PrimaryLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = PlaySwapDsTheme.colors.onSurfaceVariant
) {
    Text(
        text = text,
        style = PlaySwapDsTheme.typography.bodySmall,
        color = color,
        modifier = modifier
    )
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = PlaySwapDsTheme.colors.onSurfaceVariant
) {
    Text(
        text = text,
        style = PlaySwapDsTheme.typography.sectionLabel,
        color = color,
        modifier = modifier
    )
}

@Composable
fun BrandLogoHeader(modifier: Modifier = Modifier) {
    val colors = PlaySwapDsTheme.colors
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(PlaySwapDsTheme.shapes.small)
                .background(colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            GamePadIcon(modifier = Modifier.size(20.dp), color = colors.secondary)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Play", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.onBackground)
                Text("Swap", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.secondary)
            }
            Text(
                "COCHABAMBA",
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant,
                letterSpacing = 1.5.sp
            )
        }
    }
}

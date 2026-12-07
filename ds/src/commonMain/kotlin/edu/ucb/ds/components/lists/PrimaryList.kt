package edu.ucb.ds.components.lists

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.ucb.ds.theme.PlaySwapDsTheme

@Composable
fun PrimaryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors()
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        label = { Text(label) },
        colors = colors
    )
}

@Composable
fun RowScope.PrimaryUnderlineTab(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = PlaySwapDsTheme.colors
    Column(
        modifier = modifier.weight(1f).clickable { onClick() }.padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            color = if (selected) colors.secondary else colors.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) colors.secondary else Color.Transparent)
        )
    }
}

@Composable
fun RowScope.PrimarySegmentTab(
    title: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = PlaySwapDsTheme.colors
    val accent = colors.secondary
    Surface(
        selected = selected,
        enabled = enabled,
        onClick = onClick,
        modifier = Modifier.weight(1f),
        shape = PlaySwapDsTheme.shapes.tab,
        color = if (selected) accent.copy(alpha = 0.12f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accent) else null
    ) {
        Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                color = if (selected) accent else colors.onSurfaceVariant,
                fontSize = 13.sp
            )
        }
    }
}

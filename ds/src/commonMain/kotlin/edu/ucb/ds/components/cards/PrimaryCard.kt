package edu.ucb.ds.components.cards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import edu.ucb.ds.theme.PlaySwapDsTheme

@Composable
fun PrimaryCard(
    modifier: Modifier = Modifier,
    shape: Shape = PlaySwapDsTheme.shapes.card,
    containerColor: Color = PlaySwapDsTheme.colors.surface,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = border,
        content = content
    )
}

@Composable
fun PrimaryOutlinedCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = PlaySwapDsTheme.shapes.card,
    containerColor: Color = PlaySwapDsTheme.colors.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.outlinedCardColors(containerColor = containerColor),
        content = content
    )
}

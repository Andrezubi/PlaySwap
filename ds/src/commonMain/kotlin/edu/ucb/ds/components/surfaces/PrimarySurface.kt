package edu.ucb.ds.components.surfaces

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import edu.ucb.ds.icons.BackIcon
import edu.ucb.ds.theme.PlaySwapDsTheme

@Composable
fun PrimarySurface(
    modifier: Modifier = Modifier,
    shape: Shape = PlaySwapDsTheme.shapes.small,
    color: Color = PlaySwapDsTheme.colors.surface,
    border: BorderStroke? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = color,
        border = border,
        content = content
    )
}

@Composable
fun PrimaryBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = PlaySwapDsTheme.colors.surfaceVariant,
    contentColor: Color = PlaySwapDsTheme.colors.secondary,
    shape: Shape = PlaySwapDsTheme.shapes.badge,
    fontWeight: FontWeight = FontWeight.Bold
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = PlaySwapDsTheme.typography.caption,
            fontWeight = fontWeight,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrimaryTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    backIconColor: Color = PlaySwapDsTheme.colors.onBackground,
    titleColor: Color = PlaySwapDsTheme.colors.onBackground,
    containerColor: Color = PlaySwapDsTheme.colors.background,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Box(modifier = Modifier.statusBarsPadding()) {
        TopAppBar(
            title = {
                Text(
                    text = title,
                    color = titleColor,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        BackIcon(modifier = Modifier.size(20.dp), color = backIconColor)
                    }
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(containerColor = containerColor)
        )
    }
}

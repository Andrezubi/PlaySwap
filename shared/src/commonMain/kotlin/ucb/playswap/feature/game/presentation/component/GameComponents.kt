package ucb.playswap.feature.game.presentation.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.ucb.ds.components.buttons.PrimaryTonalButton
import edu.ucb.ds.components.cards.PrimaryCard
import edu.ucb.ds.components.surfaces.PrimaryBadge
import edu.ucb.ds.icons.AddIcon
import edu.ucb.ds.icons.CheckIcon
import edu.ucb.ds.icons.CloseIcon
import edu.ucb.ds.icons.GamePadIcon
import edu.ucb.ds.theme.PlaySwapDsTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import playswap.shared.generated.resources.*
import ucb.playswap.feature.game.domain.model.CatalogGame
import ucb.playswap.feature.game.domain.model.GameCondition
import ucb.playswap.feature.game.domain.usecase.ResolveGameCoverUseCase

@Composable
fun GameCoverImage(
    title: String,
    pictureKey: String?,
    modifier: Modifier = Modifier,
    resolveGameCover: ResolveGameCoverUseCase = koinInject()
) {
    val remoteBitmap by produceState<ImageBitmap?>(initialValue = null, pictureKey, title) {
        value = runCatching {
            resolveGameCover(pictureKey, title)?.decodeToImageBitmap()
        }.getOrNull()
    }

    if (remoteBitmap != null) {
        Image(
            bitmap = remoteBitmap!!,
            contentDescription = title,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        val fallback = fallbackDrawable(pictureKey, title)
        if (fallback != null) {
            Image(
                painter = painterResource(fallback),
                contentDescription = title,
                modifier = modifier,
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = modifier.background(PlaySwapDsTheme.colors.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                GamePadIcon(
                    modifier = Modifier.size(36.dp),
                    color = PlaySwapDsTheme.colors.onSurfaceVariant
                )
            }
        }
    }
}

internal fun fallbackDrawable(pictureKey: String?, title: String): DrawableResource? {
    val normalizedKey = pictureKey?.trim()?.lowercase()?.removeSuffix(".jpg")?.removeSuffix(".png")
    val byKey = when (normalizedKey) {
        "god_of_war" -> Res.drawable.god_of_war
        "elden_ring" -> Res.drawable.elden_ring
        "cyberpunk" -> Res.drawable.cyberpunk
        "zelda_totk" -> Res.drawable.zelda_totk
        "hogwarts_legacy" -> Res.drawable.hogwarts_legacy
        "demons_souls" -> Res.drawable.demons_souls
        "ghost_tsushima" -> Res.drawable.ghost_tsushima
        "mario_odyssey" -> Res.drawable.mario_odyssey
        "spiderman2" -> Res.drawable.spiderman2
        "tlou2" -> Res.drawable.tlou2
        else -> null
    }
    if (byKey != null) return byKey

    val lowerTitle = title.lowercase()
    return when {
        "god of war" in lowerTitle -> Res.drawable.god_of_war
        "elden ring" in lowerTitle -> Res.drawable.elden_ring
        "cyberpunk" in lowerTitle -> Res.drawable.cyberpunk
        "zelda" in lowerTitle -> Res.drawable.zelda_totk
        "hogwarts" in lowerTitle -> Res.drawable.hogwarts_legacy
        "demon" in lowerTitle -> Res.drawable.demons_souls
        "tsushima" in lowerTitle -> Res.drawable.ghost_tsushima
        "mario" in lowerTitle -> Res.drawable.mario_odyssey
        "spider-man" in lowerTitle || "spiderman" in lowerTitle -> Res.drawable.spiderman2
        "last of us" in lowerTitle -> Res.drawable.tlou2
        else -> null
    }
}

@Composable
fun GameLibraryCard(
    title: String,
    pictureKey: String?,
    badgeText: String,
    secondaryBadgeText: String? = null,
    removing: Boolean = false,
    canRemove: Boolean = true,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlaySwapDsTheme.colors
    val shapes = PlaySwapDsTheme.shapes
    PrimaryCard(modifier = modifier) {
        Column(modifier = Modifier.padding(PlaySwapDsTheme.spacing.cardInner)) {
            Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                GameCoverImage(
                    title = title,
                    pictureKey = pictureKey,
                    modifier = Modifier.fillMaxSize().clip(shapes.input)
                )
                if (canRemove) {
                    IconButton(
                        onClick = onRemove,
                        enabled = !removing,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.surface.copy(alpha = 0.85f))
                    ) {
                        if (removing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = colors.secondary
                            )
                        } else {
                            CloseIcon(
                                modifier = Modifier.size(14.dp),
                                color = colors.onSurface
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (badgeText.isNotBlank()) {
                    PrimaryBadge(
                        text = badgeText,
                        containerColor = colors.surfaceVariant,
                        contentColor = colors.secondary
                    )
                }
                if (!secondaryBadgeText.isNullOrBlank()) {
                    PrimaryBadge(
                        text = secondaryBadgeText,
                        containerColor = colors.primaryContainer.copy(alpha = 0.5f),
                        contentColor = colors.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun CatalogGameRow(
    game: CatalogGame,
    alreadyAdded: Boolean,
    submitting: Boolean,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlaySwapDsTheme.colors
    val spacing = PlaySwapDsTheme.spacing
    val shapes = PlaySwapDsTheme.shapes
    PrimaryCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(spacing.cardInner),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GameCoverImage(
                title = game.name,
                pictureKey = game.picture,
                modifier = Modifier.size(56.dp).clip(shapes.tab)
            )
            Spacer(modifier = Modifier.width(spacing.cardInner))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                game.publisher?.takeIf { it.isNotBlank() }?.let { pub ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = pub,
                        style = PlaySwapDsTheme.typography.label,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(spacing.medium))
            if (alreadyAdded) {
                Surface(
                    shape = shapes.cardLarge,
                    color = colors.secondary.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = spacing.cardInner, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.small)
                    ) {
                        CheckIcon(modifier = Modifier.size(14.dp), color = colors.secondary)
                        Text(
                            text = stringResource(Res.string.added_badge),
                            style = PlaySwapDsTheme.typography.label,
                            fontWeight = FontWeight.Bold,
                            color = colors.secondary
                        )
                    }
                }
            } else {
                PrimaryTonalButton(
                    onClick = onAddClick,
                    enabled = !submitting
                ) {
                    AddIcon(modifier = Modifier.size(16.dp), color = colors.onSecondary)
                    Spacer(modifier = Modifier.width(spacing.small))
                    Text(
                        text = stringResource(Res.string.add_button),
                        style = PlaySwapDsTheme.typography.label,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun conditionLabel(condition: GameCondition): String = when (condition) {
    GameCondition.Excellent -> stringResource(Res.string.condition_excellent)
    GameCondition.Good -> stringResource(Res.string.condition_good)
    GameCondition.Fair -> stringResource(Res.string.condition_fair)
    GameCondition.Poor -> stringResource(Res.string.condition_poor)
}

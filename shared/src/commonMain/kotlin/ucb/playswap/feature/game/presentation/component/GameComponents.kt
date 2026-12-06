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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import playswap.shared.generated.resources.Res
import playswap.shared.generated.resources.add_button
import playswap.shared.generated.resources.added_badge
import playswap.shared.generated.resources.condition_excellent
import playswap.shared.generated.resources.condition_fair
import playswap.shared.generated.resources.condition_good
import playswap.shared.generated.resources.condition_poor
import playswap.shared.generated.resources.cyberpunk
import playswap.shared.generated.resources.demons_souls
import playswap.shared.generated.resources.elden_ring
import playswap.shared.generated.resources.ghost_tsushima
import playswap.shared.generated.resources.god_of_war
import playswap.shared.generated.resources.hogwarts_legacy
import playswap.shared.generated.resources.mario_odyssey
import playswap.shared.generated.resources.remove_item
import playswap.shared.generated.resources.spiderman2
import playswap.shared.generated.resources.status_reserved
import playswap.shared.generated.resources.tlou2
import playswap.shared.generated.resources.zelda_totk
import ucb.playswap.core.theme.AddIcon
import ucb.playswap.core.theme.CheckIcon
import ucb.playswap.core.theme.CloseIcon
import ucb.playswap.core.theme.GamePadIcon
import ucb.playswap.feature.game.domain.model.CatalogGame
import ucb.playswap.feature.game.domain.model.GameCondition
import ucb.playswap.feature.game.domain.repository.GameImageRepository

@Composable
fun GameCoverImage(
    title: String,
    pictureKey: String?,
    modifier: Modifier = Modifier,
    imageRepository: GameImageRepository = koinInject()
) {
    val remoteBitmap by produceState<ImageBitmap?>(initialValue = null, pictureKey, title) {
        value = runCatching {
            imageRepository.resolveImageBytes(pictureKey, title)?.decodeToImageBitmap()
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
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                GamePadIcon(
                    modifier = Modifier.size(36.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                GameCoverImage(
                    title = title,
                    pictureKey = pictureKey,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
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
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                    ) {
                        if (removing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        } else {
                            CloseIcon(
                                modifier = Modifier.size(14.dp),
                                color = MaterialTheme.colorScheme.onSurface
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
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (badgeText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = badgeText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!secondaryBadgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = secondaryBadgeText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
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
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GameCoverImage(
                title = game.name,
                pictureKey = game.picture,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                game.publisher?.takeIf { it.isNotBlank() }?.let { pub ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = pub,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (alreadyAdded) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CheckIcon(
                            modifier = Modifier.size(14.dp),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = stringResource(Res.string.added_badge),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            } else {
                FilledTonalButton(
                    onClick = onAddClick,
                    enabled = !submitting,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    AddIcon(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onSecondary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(Res.string.add_button),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun conditionLabel(condition: GameCondition): String = when (condition) {
    GameCondition.Excellent -> stringResource(playswap.shared.generated.resources.Res.string.condition_excellent)
    GameCondition.Good -> stringResource(playswap.shared.generated.resources.Res.string.condition_good)
    GameCondition.Fair -> stringResource(playswap.shared.generated.resources.Res.string.condition_fair)
    GameCondition.Poor -> stringResource(playswap.shared.generated.resources.Res.string.condition_poor)
}

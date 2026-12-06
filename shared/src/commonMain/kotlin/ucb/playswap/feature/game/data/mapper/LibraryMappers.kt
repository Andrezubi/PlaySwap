package ucb.playswap.feature.game.data.mapper

import ucb.playswap.feature.game.data.dto.CatalogGameDto
import ucb.playswap.feature.game.data.dto.ConsoleDto
import ucb.playswap.feature.game.data.dto.ConsoleRefDto
import ucb.playswap.feature.game.data.dto.OwnedCopyDto
import ucb.playswap.feature.game.data.dto.WishlistItemDto
import ucb.playswap.feature.game.domain.model.CatalogGame
import ucb.playswap.feature.game.domain.model.ConsoleItem
import ucb.playswap.feature.game.domain.model.ConsoleRef
import ucb.playswap.feature.game.domain.model.GameCondition
import ucb.playswap.feature.game.domain.model.OwnedGameCopy
import ucb.playswap.feature.game.domain.model.WishlistItem

internal fun ConsoleDto.toDomain() = ConsoleItem(
    id = id,
    name = name,
    manufacturer = manufacturer,
    picture = picture
)

internal fun ConsoleRefDto.toDomain() = ConsoleRef(
    id = id,
    name = name
)

internal fun CatalogGameDto.toDomain() = CatalogGame(
    id = id,
    name = name,
    picture = picture,
    publisher = publisher,
    consoles = consoles.map { it.toDomain() }
)

internal fun OwnedCopyDto.toDomain() = OwnedGameCopy(
    id = id,
    gameId = gameId,
    consoleId = consoleId,
    title = title,
    console = console,
    condition = GameCondition.fromApi(condition),
    listingStatus = listingStatus,
    editionName = editionName,
    picture = picture
)

internal fun WishlistItemDto.toDomain() = WishlistItem(
    id = id,
    gameId = gameId,
    title = title,
    picture = picture,
    consoles = consoles,
    createdAt = createdAt
)

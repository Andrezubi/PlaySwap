package ucb.playswap.feature.exchange.data.mapper

import ucb.playswap.feature.exchange.data.dto.ComparisonDto
import ucb.playswap.feature.exchange.data.dto.CopyDto
import ucb.playswap.feature.exchange.data.dto.ExchangeDto
import ucb.playswap.feature.exchange.domain.model.Comparison
import ucb.playswap.feature.exchange.domain.model.Copy
import ucb.playswap.feature.exchange.domain.model.ExchangeRow

internal fun CopyDto.toDomain(): Copy = Copy(
    id = id,
    ownerId = ownerId,
    ownerName = ownerName,
    title = title,
    console = console,
    matchType = matchType
)

internal fun ComparisonDto.toDomain(): Comparison {
    val targetDomain = target.toDomain()
    return Comparison(
        target = targetDomain,
        ownWishlist = ownWishlist,
        theirWishlist = theirWishlist,
        compatibility = compatibility,
        theirCopies = theirCopies.map { it.toDomain() }.ifEmpty { listOf(targetDomain) }
    )
}

internal fun ExchangeDto.toDomain(): ExchangeRow = ExchangeRow(
    id = id,
    status = status,
    counterpart = counterpart,
    offered = offeredTitles,
    requested = requestedTitles,
    canAccept = canAccept,
    dueDate = dueDate,
    returnConfirmedByMe = returnConfirmedByMe
)

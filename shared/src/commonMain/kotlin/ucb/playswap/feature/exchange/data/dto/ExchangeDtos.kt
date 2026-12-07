package ucb.playswap.feature.exchange.data.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class PageDto<T>(
    val items: List<T>,
    val page: Int,
    val pageSize: Int,
    val totalCount: Int
)

@Serializable
data class CopyDto(
    val id: Long,
    val ownerId: Long,
    val ownerName: String,
    val title: String,
    val console: String,
    val matchType: String? = null
)

@Serializable
data class ComparisonDto(
    val target: CopyDto,
    val theirCopies: List<CopyDto> = emptyList(),
    val ownWishlist: List<String>,
    val theirWishlist: List<String>,
    val compatibility: Int
)

@Serializable
data class MeDto(
    val name: String
)

@Serializable
data class ExchangeDto(
    val id: Long,
    val status: String,
    val counterpart: String,
    val offeredTitles: List<String>,
    val requestedTitles: List<String>,
    val canAccept: Boolean,
    val dueDate: String? = null,
    val returnConfirmedByMe: Boolean = false
)

@Serializable
data class ProposalDto(
    val receiverUserId: Long,
    val offeredCopyIds: List<Long>,
    val requestedCopyIds: List<Long>,
    val startDate: String,
    val dueDate: String
)

@Serializable
data class CreatedDto(
    val id: Long
)

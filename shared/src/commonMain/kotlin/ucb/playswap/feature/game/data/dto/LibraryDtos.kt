package ucb.playswap.feature.game.data.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class LibraryPageDto<T>(
    val items: List<T>,
    val page: Int,
    val pageSize: Int,
    val totalCount: Int
)

@Serializable
internal data class ConsoleDto(
    val id: Long,
    val name: String,
    val manufacturer: String,
    val picture: String? = null
)

@Serializable
internal data class ConsoleRefDto(
    val id: Long,
    val name: String
)

@Serializable
internal data class CatalogGameDto(
    val id: Long,
    val name: String,
    val picture: String? = null,
    val publisher: String? = null,
    val consoles: List<ConsoleRefDto> = emptyList()
)

@Serializable
internal data class OwnedCopyDto(
    val id: Long,
    val gameId: Long,
    val consoleId: Long,
    val title: String,
    val console: String,
    val condition: String,
    val listingStatus: String,
    val editionName: String? = null,
    val picture: String? = null
)

@Serializable
internal data class CreateCopyRequestDto(
    val gameId: Long,
    val consoleId: Long,
    val condition: String,
    val editionName: String? = null
)

@Serializable
internal data class WishlistItemDto(
    val id: Long,
    val gameId: Long,
    val title: String,
    val picture: String? = null,
    val consoles: List<String> = emptyList(),
    val createdAt: String
)

@Serializable
internal data class AddWishlistRequestDto(
    val gameId: Long
)

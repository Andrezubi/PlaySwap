package ucb.playswap.feature.game.data.datasource

import ucb.playswap.feature.game.data.dto.CatalogGameDto
import ucb.playswap.feature.game.data.dto.ConsoleDto
import ucb.playswap.feature.game.data.dto.CreateCopyRequestDto
import ucb.playswap.feature.game.data.dto.OwnedCopyDto
import ucb.playswap.feature.game.data.dto.WishlistItemDto

interface GameLibraryRemoteDataSource {
    suspend fun fetchConsoles(): List<ConsoleDto>
    suspend fun fetchGames(query: String, consoleId: Long?): List<CatalogGameDto>
    suspend fun fetchOwnedCopies(): List<OwnedCopyDto>
    suspend fun addOwnedCopy(request: CreateCopyRequestDto): OwnedCopyDto
    suspend fun removeOwnedCopy(copyId: Long)
    suspend fun fetchWishlist(): List<WishlistItemDto>
    suspend fun addToWishlist(gameId: Long): WishlistItemDto
    suspend fun removeFromWishlist(gameId: Long)
}

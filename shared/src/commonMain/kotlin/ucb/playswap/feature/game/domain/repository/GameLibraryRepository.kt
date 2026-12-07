package ucb.playswap.feature.game.domain.repository

import ucb.playswap.feature.game.domain.model.CatalogGame
import ucb.playswap.feature.game.domain.model.ConsoleItem
import ucb.playswap.feature.game.domain.model.GameCondition
import ucb.playswap.feature.game.domain.model.OwnedGameCopy
import ucb.playswap.feature.game.domain.model.WishlistItem

interface GameLibraryRepository {
    suspend fun consoles(): List<ConsoleItem>
    suspend fun games(query: String = "", consoleId: Long? = null): List<CatalogGame>
    suspend fun ownedCopies(): List<OwnedGameCopy>
    suspend fun addOwnedCopy(
        gameId: Long,
        consoleId: Long,
        condition: GameCondition,
        editionName: String? = null
    ): OwnedGameCopy
    suspend fun removeOwnedCopy(copyId: Long)
    suspend fun wishlist(): List<WishlistItem>
    suspend fun addToWishlist(gameId: Long): WishlistItem
    suspend fun removeFromWishlist(gameId: Long)
}

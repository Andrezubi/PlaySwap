package ucb.playswap.feature.game.domain.usecase

import ucb.playswap.feature.game.domain.model.CatalogGame
import ucb.playswap.feature.game.domain.model.ConsoleItem
import ucb.playswap.feature.game.domain.model.GameCondition
import ucb.playswap.feature.game.domain.model.OwnedGameCopy
import ucb.playswap.feature.game.domain.model.WishlistItem
import ucb.playswap.feature.game.domain.repository.GameImageRepository
import ucb.playswap.feature.game.domain.repository.GameLibraryRepository

class GetConsolesUseCase(private val repository: GameLibraryRepository) {
    suspend operator fun invoke(): List<ConsoleItem> = repository.consoles()
}

class GetCatalogGamesUseCase(private val repository: GameLibraryRepository) {
    suspend operator fun invoke(query: String = "", consoleId: Long? = null): List<CatalogGame> =
        repository.games(query, consoleId)
}

class GetOwnedCopiesUseCase(private val repository: GameLibraryRepository) {
    suspend operator fun invoke(): List<OwnedGameCopy> = repository.ownedCopies()
}

class AddOwnedCopyUseCase(private val repository: GameLibraryRepository) {
    suspend operator fun invoke(
        gameId: Long,
        consoleId: Long,
        condition: GameCondition,
        editionName: String? = null
    ): OwnedGameCopy = repository.addOwnedCopy(gameId, consoleId, condition, editionName)
}

class RemoveOwnedCopyUseCase(private val repository: GameLibraryRepository) {
    suspend operator fun invoke(copyId: Long) = repository.removeOwnedCopy(copyId)
}

class GetWishlistUseCase(private val repository: GameLibraryRepository) {
    suspend operator fun invoke(): List<WishlistItem> = repository.wishlist()
}

class AddToWishlistUseCase(private val repository: GameLibraryRepository) {
    suspend operator fun invoke(gameId: Long): WishlistItem = repository.addToWishlist(gameId)
}

class RemoveFromWishlistUseCase(private val repository: GameLibraryRepository) {
    suspend operator fun invoke(gameId: Long) = repository.removeFromWishlist(gameId)
}

class ResolveGameCoverUseCase(private val repository: GameImageRepository) {
    suspend operator fun invoke(pictureKey: String?, title: String? = null): ByteArray? =
        repository.resolveImageBytes(pictureKey, title)
}

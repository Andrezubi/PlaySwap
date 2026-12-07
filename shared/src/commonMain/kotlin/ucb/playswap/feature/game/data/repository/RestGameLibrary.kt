package ucb.playswap.feature.game.data.repository

import io.ktor.client.HttpClient
import ucb.playswap.feature.game.data.datasource.GameLibraryRemoteDataSource
import ucb.playswap.feature.game.data.dto.CreateCopyRequestDto
import ucb.playswap.feature.game.data.mapper.toDomain
import ucb.playswap.feature.game.data.service.GameLibraryService
import ucb.playswap.feature.game.domain.model.CatalogGame
import ucb.playswap.feature.game.domain.model.ConsoleItem
import ucb.playswap.feature.game.domain.model.GameCondition
import ucb.playswap.feature.game.domain.model.OwnedGameCopy
import ucb.playswap.feature.game.domain.model.WishlistItem
import ucb.playswap.feature.game.domain.repository.GameLibraryRepository

class RestGameLibrary(
    private val remoteDataSource: GameLibraryRemoteDataSource
) : GameLibraryRepository {

    constructor(client: HttpClient) : this(GameLibraryService(client))

    override suspend fun consoles(): List<ConsoleItem> =
        remoteDataSource.fetchConsoles().map { it.toDomain() }

    override suspend fun games(query: String, consoleId: Long?): List<CatalogGame> =
        remoteDataSource.fetchGames(query, consoleId).map { it.toDomain() }

    override suspend fun ownedCopies(): List<OwnedGameCopy> =
        remoteDataSource.fetchOwnedCopies().map { it.toDomain() }

    override suspend fun addOwnedCopy(
        gameId: Long,
        consoleId: Long,
        condition: GameCondition,
        editionName: String?
    ): OwnedGameCopy = remoteDataSource.addOwnedCopy(
        CreateCopyRequestDto(
            gameId = gameId,
            consoleId = consoleId,
            condition = condition.apiValue,
            editionName = editionName?.trim()?.takeIf { it.isNotEmpty() }
        )
    ).toDomain()

    override suspend fun removeOwnedCopy(copyId: Long) {
        remoteDataSource.removeOwnedCopy(copyId)
    }

    override suspend fun wishlist(): List<WishlistItem> =
        remoteDataSource.fetchWishlist().map { it.toDomain() }

    override suspend fun addToWishlist(gameId: Long): WishlistItem =
        remoteDataSource.addToWishlist(gameId).toDomain()

    override suspend fun removeFromWishlist(gameId: Long) {
        remoteDataSource.removeFromWishlist(gameId)
    }
}

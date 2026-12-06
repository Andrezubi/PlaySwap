package ucb.playswap.feature.game.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ucb.playswap.core.network.apiCall
import ucb.playswap.feature.game.data.dto.AddWishlistRequestDto
import ucb.playswap.feature.game.data.dto.CatalogGameDto
import ucb.playswap.feature.game.data.dto.ConsoleDto
import ucb.playswap.feature.game.data.dto.CreateCopyRequestDto
import ucb.playswap.feature.game.data.dto.LibraryPageDto
import ucb.playswap.feature.game.data.dto.OwnedCopyDto
import ucb.playswap.feature.game.data.dto.WishlistItemDto
import ucb.playswap.feature.game.data.mapper.toDomain
import ucb.playswap.feature.game.domain.model.CatalogGame
import ucb.playswap.feature.game.domain.model.ConsoleItem
import ucb.playswap.feature.game.domain.model.GameCondition
import ucb.playswap.feature.game.domain.model.OwnedGameCopy
import ucb.playswap.feature.game.domain.model.WishlistItem
import ucb.playswap.feature.game.domain.repository.GameLibraryRepository

class RestGameLibrary(private val client: HttpClient) : GameLibraryRepository {

    private suspend fun <T> pages(load: suspend (Int) -> LibraryPageDto<T>): List<T> = apiCall {
        buildList {
            var number = 1
            do {
                val page = load(number++)
                addAll(page.items)
            } while (page.items.isNotEmpty() && size < page.totalCount)
        }
    }

    override suspend fun consoles(): List<ConsoleItem> = apiCall {
        client.get("consoles").body<List<ConsoleDto>>().map { it.toDomain() }
    }

    override suspend fun games(query: String, consoleId: Long?): List<CatalogGame> = pages { page ->
        client.get("games") {
            if (query.isNotBlank()) parameter("q", query.trim())
            consoleId?.let { parameter("consoleId", it) }
            parameter("page", page)
            parameter("pageSize", 50)
        }.body<LibraryPageDto<CatalogGameDto>>()
    }.map { it.toDomain() }

    override suspend fun ownedCopies(): List<OwnedGameCopy> = pages { page ->
        client.get("library/copies") {
            parameter("page", page)
            parameter("pageSize", 50)
        }.body<LibraryPageDto<OwnedCopyDto>>()
    }.map { it.toDomain() }

    override suspend fun addOwnedCopy(
        gameId: Long,
        consoleId: Long,
        condition: GameCondition,
        editionName: String?
    ): OwnedGameCopy = apiCall {
        client.post("library/copies") {
            setBody(
                CreateCopyRequestDto(
                    gameId = gameId,
                    consoleId = consoleId,
                    condition = condition.apiValue,
                    editionName = editionName?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }.body<OwnedCopyDto>().toDomain()
    }

    override suspend fun removeOwnedCopy(copyId: Long) {
        apiCall {
            client.delete("library/copies/$copyId")
        }
    }

    override suspend fun wishlist(): List<WishlistItem> = pages { page ->
        client.get("wishlist") {
            parameter("page", page)
            parameter("pageSize", 50)
        }.body<LibraryPageDto<WishlistItemDto>>()
    }.map { it.toDomain() }

    override suspend fun addToWishlist(gameId: Long): WishlistItem = apiCall {
        client.post("wishlist") {
            setBody(AddWishlistRequestDto(gameId = gameId))
        }.body<WishlistItemDto>().toDomain()
    }

    override suspend fun removeFromWishlist(gameId: Long) {
        apiCall {
            client.delete("wishlist/$gameId")
        }
    }
}

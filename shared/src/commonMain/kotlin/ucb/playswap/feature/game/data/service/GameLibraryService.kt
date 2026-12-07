package ucb.playswap.feature.game.data.service

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ucb.playswap.core.network.apiCall
import ucb.playswap.feature.game.data.datasource.GameLibraryRemoteDataSource
import ucb.playswap.feature.game.data.dto.AddWishlistRequestDto
import ucb.playswap.feature.game.data.dto.CatalogGameDto
import ucb.playswap.feature.game.data.dto.ConsoleDto
import ucb.playswap.feature.game.data.dto.CreateCopyRequestDto
import ucb.playswap.feature.game.data.dto.LibraryPageDto
import ucb.playswap.feature.game.data.dto.OwnedCopyDto
import ucb.playswap.feature.game.data.dto.WishlistItemDto

class GameLibraryService(
    private val client: HttpClient
) : GameLibraryRemoteDataSource {

    private suspend fun <T> pages(load: suspend (Int) -> LibraryPageDto<T>): List<T> = apiCall {
        buildList {
            var number = 1
            do {
                val page = load(number++)
                addAll(page.items)
            } while (page.items.isNotEmpty() && size < page.totalCount)
        }
    }

    override suspend fun fetchConsoles(): List<ConsoleDto> = apiCall {
        client.get("consoles").body<List<ConsoleDto>>()
    }

    override suspend fun fetchGames(query: String, consoleId: Long?): List<CatalogGameDto> = pages { page ->
        client.get("games") {
            if (query.isNotBlank()) parameter("q", query.trim())
            consoleId?.let { parameter("consoleId", it) }
            parameter("page", page)
            parameter("pageSize", 50)
        }.body<LibraryPageDto<CatalogGameDto>>()
    }

    override suspend fun fetchOwnedCopies(): List<OwnedCopyDto> = pages { page ->
        client.get("library/copies") {
            parameter("page", page)
            parameter("pageSize", 50)
        }.body<LibraryPageDto<OwnedCopyDto>>()
    }

    override suspend fun addOwnedCopy(request: CreateCopyRequestDto): OwnedCopyDto = apiCall {
        client.post("library/copies") {
            setBody(request)
        }.body<OwnedCopyDto>()
    }

    override suspend fun removeOwnedCopy(copyId: Long) {
        apiCall {
            client.delete("library/copies/$copyId")
        }
    }

    override suspend fun fetchWishlist(): List<WishlistItemDto> = pages { page ->
        client.get("wishlist") {
            parameter("page", page)
            parameter("pageSize", 50)
        }.body<LibraryPageDto<WishlistItemDto>>()
    }

    override suspend fun addToWishlist(gameId: Long): WishlistItemDto = apiCall {
        client.post("wishlist") {
            setBody(AddWishlistRequestDto(gameId = gameId))
        }.body<WishlistItemDto>()
    }

    override suspend fun removeFromWishlist(gameId: Long) {
        apiCall {
            client.delete("wishlist/$gameId")
        }
    }
}

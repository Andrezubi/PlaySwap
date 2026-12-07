package ucb.playswap.feature.exchange.data.service

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ucb.playswap.core.network.apiCall
import ucb.playswap.feature.exchange.data.datasource.ExchangeRemoteDataSource
import ucb.playswap.feature.exchange.data.dto.ComparisonDto
import ucb.playswap.feature.exchange.data.dto.CopyDto
import ucb.playswap.feature.exchange.data.dto.CreatedDto
import ucb.playswap.feature.exchange.data.dto.ExchangeDto
import ucb.playswap.feature.exchange.data.dto.MeDto
import ucb.playswap.feature.exchange.data.dto.PageDto
import ucb.playswap.feature.exchange.data.dto.ProposalDto

class ExchangeService(
    private val client: HttpClient
) : ExchangeRemoteDataSource {

    private suspend fun <T> pages(load: suspend (Int) -> PageDto<T>): List<T> = apiCall {
        buildList {
            var number = 1
            do {
                val page = load(number++)
                addAll(page.items)
            } while (page.items.isNotEmpty() && size < page.totalCount)
        }
    }

    override suspend fun fetchCopies(mine: Boolean, query: String, console: String?): List<CopyDto> = pages { page ->
        client.get("copies") {
            parameter("scope", if (mine) "mine" else "others")
            parameter("q", query)
            console?.let { parameter("console", it) }
            parameter("page", page)
        }.body<PageDto<CopyDto>>()
    }

    override suspend fun fetchMatches(query: String, console: String?): List<CopyDto> = pages { page ->
        client.get("copies") {
            parameter("scope", "matches")
            parameter("q", query)
            console?.let { parameter("console", it) }
            parameter("page", page)
        }.body<PageDto<CopyDto>>()
    }

    override suspend fun fetchComparison(id: Long): ComparisonDto = apiCall {
        client.get("copies/$id/comparison").body<ComparisonDto>()
    }

    override suspend fun fetchCurrentName(): String = apiCall {
        client.get("auth/me").body<MeDto>().name
    }

    override suspend fun propose(proposal: ProposalDto) {
        apiCall {
            client.post("exchanges") {
                setBody(proposal)
            }.body<CreatedDto>()
        }
    }

    override suspend fun fetchExchanges(tab: String, counterpartId: Long?): List<ExchangeDto> = pages { page ->
        client.get("exchanges") {
            parameter("tab", tab)
            parameter("page", page)
            counterpartId?.let { parameter("counterpartId", it) }
        }.body<PageDto<ExchangeDto>>()
    }

    override suspend fun reject(id: Long) {
        apiCall { client.post("exchanges/$id/reject") }
    }

    override suspend fun confirmReturn(id: Long) {
        apiCall { client.post("exchanges/$id/confirm-return") }
    }

    override suspend fun accept(id: Long) {
        apiCall { client.post("exchanges/$id/accept") }
    }
}

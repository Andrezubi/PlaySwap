package ucb.playswap.feature.exchange.data.repository

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import ucb.playswap.core.network.apiCall
import ucb.playswap.feature.exchange.domain.model.*
import ucb.playswap.feature.exchange.domain.repository.ExchangeRepository

@Serializable internal data class Page<T>(val items: List<T>, val page: Int, val pageSize: Int, val totalCount: Int)
@Serializable internal data class CopyDto(val id: Long, val ownerId: Long, val ownerName: String, val title: String, val console: String, val matchType: String? = null) {
    fun domain() = Copy(id, ownerId, ownerName, title, console, matchType)
}
@Serializable private data class ComparisonDto(val target: CopyDto, val theirCopies: List<CopyDto> = emptyList(), val ownWishlist: List<String>, val theirWishlist: List<String>, val compatibility: Int)
@Serializable private data class MeDto(val name: String)
@Serializable private data class ExchangeDto(val id: Long, val status: String, val counterpart: String,
    val offeredTitles: List<String>, val requestedTitles: List<String>, val canAccept: Boolean, val dueDate: String? = null, val returnConfirmedByMe: Boolean = false)
@Serializable private data class ProposalDto(val receiverUserId: Long, val offeredCopyIds: List<Long>, val requestedCopyIds: List<Long>,
    val startDate: String, val dueDate: String)
@Serializable private data class CreatedDto(val id: Long)

class RestExchanges(private val client: HttpClient) : ExchangeRepository {
    private suspend fun <T> pages(load: suspend (Int) -> Page<T>): List<T> = apiCall {
        buildList {
            var number = 1
            do {
                val page = load(number++)
                addAll(page.items)
            } while (page.items.isNotEmpty() && size < page.totalCount)
        }
    }

    override suspend fun copies(mine: Boolean, query: String, console: String?) = pages { page ->
        client.get("copies") {
            parameter("scope", if (mine) "mine" else "others")
            parameter("q", query)
            console?.let { parameter("console", it) }
            parameter("page", page)
        }.body<Page<CopyDto>>()
    }.map(CopyDto::domain)

    override suspend fun matches(query: String, console: String?) = pages { page ->
        client.get("copies") {
            parameter("scope", "matches")
            parameter("q", query)
            console?.let { parameter("console", it) }
            parameter("page", page)
        }.body<Page<CopyDto>>()
    }.map(CopyDto::domain)

    override suspend fun comparison(id: Long) = apiCall {
        val dto = client.get("copies/$id/comparison").body<ComparisonDto>()
        val target = dto.target.domain()
        val theirCopies = dto.theirCopies.map(CopyDto::domain).ifEmpty { listOf(target) }
        Comparison(target, dto.ownWishlist, dto.theirWishlist, dto.compatibility, theirCopies)
    }

    override suspend fun currentName() = apiCall { client.get("auth/me").body<MeDto>().name }

    override suspend fun propose(proposal: Proposal) {
        val start = Clock.System.now()
        apiCall {
            client.post("exchanges") {
                setBody(ProposalDto(proposal.receiverId, proposal.offered, proposal.requested,
                    start.toString(), (start + proposal.days.days).toString()))
            }.body<CreatedDto>()
        }
    }

    override suspend fun exchanges(tab: String, counterpartId: Long?) = pages { page ->
        client.get("exchanges") {
            parameter("tab", tab)
            parameter("page", page)
            counterpartId?.let { parameter("counterpartId", it) }
        }.body<Page<ExchangeDto>>()
    }.map { ExchangeRow(it.id, it.status, it.counterpart, it.offeredTitles, it.requestedTitles, it.canAccept, it.dueDate, it.returnConfirmedByMe) }

    override suspend fun reject(id: Long) { apiCall { client.post("exchanges/$id/reject") } }
    override suspend fun confirmReturn(id: Long) { apiCall { client.post("exchanges/$id/confirm-return") } }
    override suspend fun accept(id: Long) { apiCall { client.post("exchanges/$id/accept") } }
}

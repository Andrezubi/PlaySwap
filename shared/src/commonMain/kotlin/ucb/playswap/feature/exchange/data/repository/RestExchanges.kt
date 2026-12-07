package ucb.playswap.feature.exchange.data.repository

import io.ktor.client.HttpClient
import ucb.playswap.feature.exchange.data.datasource.ExchangeRemoteDataSource
import ucb.playswap.feature.exchange.data.dto.ProposalDto
import ucb.playswap.feature.exchange.data.mapper.toDomain
import ucb.playswap.feature.exchange.data.service.ExchangeService
import ucb.playswap.feature.exchange.domain.model.Comparison
import ucb.playswap.feature.exchange.domain.model.Copy
import ucb.playswap.feature.exchange.domain.model.ExchangeRow
import ucb.playswap.feature.exchange.domain.model.Proposal
import ucb.playswap.feature.exchange.domain.repository.ExchangeRepository
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

class RestExchanges(
    private val remoteDataSource: ExchangeRemoteDataSource
) : ExchangeRepository {

    constructor(client: HttpClient) : this(ExchangeService(client))

    override suspend fun copies(mine: Boolean, query: String, console: String?): List<Copy> =
        remoteDataSource.fetchCopies(mine, query, console).map { it.toDomain() }

    override suspend fun matches(query: String, console: String?): List<Copy> =
        remoteDataSource.fetchMatches(query, console).map { it.toDomain() }

    override suspend fun comparison(id: Long): Comparison =
        remoteDataSource.fetchComparison(id).toDomain()

    override suspend fun currentName(): String =
        remoteDataSource.fetchCurrentName()

    override suspend fun propose(proposal: Proposal) {
        val start = Clock.System.now()
        remoteDataSource.propose(
            ProposalDto(
                receiverUserId = proposal.receiverId,
                offeredCopyIds = proposal.offered,
                requestedCopyIds = proposal.requested,
                startDate = start.toString(),
                dueDate = (start + proposal.days.days).toString()
            )
        )
    }

    override suspend fun exchanges(tab: String, counterpartId: Long?): List<ExchangeRow> =
        remoteDataSource.fetchExchanges(tab, counterpartId).map { it.toDomain() }

    override suspend fun reject(id: Long) = remoteDataSource.reject(id)

    override suspend fun confirmReturn(id: Long) = remoteDataSource.confirmReturn(id)

    override suspend fun accept(id: Long) = remoteDataSource.accept(id)
}

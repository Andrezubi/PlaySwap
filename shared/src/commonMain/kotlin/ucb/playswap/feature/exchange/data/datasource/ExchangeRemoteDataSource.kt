package ucb.playswap.feature.exchange.data.datasource

import ucb.playswap.feature.exchange.data.dto.ComparisonDto
import ucb.playswap.feature.exchange.data.dto.CopyDto
import ucb.playswap.feature.exchange.data.dto.ExchangeDto
import ucb.playswap.feature.exchange.data.dto.ProposalDto

interface ExchangeRemoteDataSource {
    suspend fun fetchCopies(mine: Boolean, query: String, console: String?): List<CopyDto>
    suspend fun fetchMatches(query: String, console: String?): List<CopyDto>
    suspend fun fetchComparison(id: Long): ComparisonDto
    suspend fun fetchCurrentName(): String
    suspend fun propose(proposal: ProposalDto)
    suspend fun fetchExchanges(tab: String, counterpartId: Long?): List<ExchangeDto>
    suspend fun reject(id: Long)
    suspend fun confirmReturn(id: Long)
    suspend fun accept(id: Long)
}

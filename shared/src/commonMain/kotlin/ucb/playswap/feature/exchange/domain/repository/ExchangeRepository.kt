package ucb.playswap.feature.exchange.domain.repository

import ucb.playswap.feature.exchange.domain.model.*

interface ExchangeRepository {
    suspend fun copies(mine: Boolean, query: String = "", console: String? = null): List<Copy>
    suspend fun matches(query: String = "", console: String? = null): List<Copy> = copies(false, query, console)
    suspend fun comparison(id: Long): Comparison
    suspend fun currentName(): String
    suspend fun propose(proposal: Proposal)
    suspend fun exchanges(tab: String, counterpartId: Long? = null): List<ExchangeRow>
    suspend fun reject(id: Long)
    suspend fun confirmReturn(id: Long)
    suspend fun accept(id: Long)
}

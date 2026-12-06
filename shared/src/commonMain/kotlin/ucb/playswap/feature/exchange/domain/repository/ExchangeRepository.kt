package ucb.playswap.feature.exchange.domain.repository

import ucb.playswap.feature.exchange.domain.model.*

interface ExchangeRepository {
    suspend fun copies(mine: Boolean, query: String = "", console: String? = null): List<Copy>
    suspend fun comparison(id: Long): Comparison
    suspend fun currentName(): String
    suspend fun propose(proposal: Proposal)
    suspend fun exchanges(tab: String): List<ExchangeRow>
    suspend fun accept(id: Long)
}

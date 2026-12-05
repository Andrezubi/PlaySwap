package ucb.playswap.feature.exchange.domain.repository

import ucb.playswap.feature.exchange.domain.model.*

interface ExchangeRepository {
    suspend fun copies(mine: Boolean, query: String = ""): List<Copy>
    suspend fun copy(id: Long): Copy
    suspend fun propose(proposal: Proposal)
    suspend fun exchanges(tab: String): List<ExchangeRow>
    suspend fun accept(id: Long)
}

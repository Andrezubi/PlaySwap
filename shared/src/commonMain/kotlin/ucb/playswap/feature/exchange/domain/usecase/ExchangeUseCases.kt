package ucb.playswap.feature.exchange.domain.usecase

import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.feature.exchange.domain.model.Comparison
import ucb.playswap.feature.exchange.domain.model.Copy
import ucb.playswap.feature.exchange.domain.model.ExchangeRow
import ucb.playswap.feature.exchange.domain.model.Proposal
import ucb.playswap.feature.exchange.domain.repository.ExchangeRepository

class GetCatalogCopiesUseCase(private val repository: ExchangeRepository) {
    suspend operator fun invoke(mine: Boolean, query: String = "", console: String? = null): List<Copy> =
        repository.copies(mine, query, console)
}

class GetMatchCopiesUseCase(private val repository: ExchangeRepository) {
    suspend operator fun invoke(query: String = "", console: String? = null): List<Copy> =
        repository.matches(query, console)
}

class GetLibraryComparisonUseCase(private val repository: ExchangeRepository) {
    suspend operator fun invoke(id: Long): Comparison = try {
        repository.comparison(id)
    } catch (e: ApiFailure) {
        if (e.reason == Failure.Missing) throw ApiFailure(Failure.Conflict)
        throw e
    }
}

class GetCurrentUserNameUseCase(private val repository: ExchangeRepository) {
    suspend operator fun invoke(): String = repository.currentName()
}

class ProposeExchangeUseCase(private val repository: ExchangeRepository) {
    suspend operator fun invoke(proposal: Proposal) {
        if (!proposal.valid()) throw ApiFailure(Failure.Validation)
        repository.propose(proposal)
    }
}

class GetExchangesUseCase(private val repository: ExchangeRepository) {
    suspend operator fun invoke(tab: String, counterpartId: Long? = null): List<ExchangeRow> =
        repository.exchanges(tab, counterpartId)
}

class AcceptExchangeUseCase(private val repository: ExchangeRepository) {
    suspend operator fun invoke(id: Long) = repository.accept(id)
}

class RejectExchangeUseCase(private val repository: ExchangeRepository) {
    suspend operator fun invoke(id: Long) = repository.reject(id)
}

class ConfirmExchangeReturnUseCase(private val repository: ExchangeRepository) {
    suspend operator fun invoke(id: Long) = repository.confirmReturn(id)
}

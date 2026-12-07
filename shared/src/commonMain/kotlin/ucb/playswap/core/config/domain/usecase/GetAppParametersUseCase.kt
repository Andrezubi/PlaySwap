package ucb.playswap.core.config.domain.usecase

import ucb.playswap.core.config.AppParameters
import ucb.playswap.core.config.RemoteConfigRepository

class GetAppParametersUseCase(
    private val repository: RemoteConfigRepository
) {
    suspend operator fun invoke(): AppParameters = repository.fetch()
}

package ucb.playswap.feature.auth.domain.usecase

import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.feature.auth.domain.repository.AuthRepository

class LoginUseCase(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) throw ApiFailure(Failure.Validation)
        repository.login(email, password)
    }
}

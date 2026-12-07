package ucb.playswap.feature.auth.domain.usecase

import ucb.playswap.feature.auth.domain.model.RegisterData
import ucb.playswap.feature.auth.domain.model.RegistrationConsole
import ucb.playswap.feature.auth.domain.repository.AuthRepository

class RegisterUseCase(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(data: RegisterData): Long = repository.register(data)
}

class GetRegistrationConsolesUseCase(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): List<RegistrationConsole> = repository.getRegistrationConsoles()
}

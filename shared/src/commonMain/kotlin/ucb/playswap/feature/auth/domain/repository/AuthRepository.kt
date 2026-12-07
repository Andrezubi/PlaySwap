package ucb.playswap.feature.auth.domain.repository

import ucb.playswap.feature.auth.domain.model.RegisterData
import ucb.playswap.feature.auth.domain.model.RegistrationConsole

interface AuthRepository {

    suspend fun login(
        email: String,
        pass: String
    )

    suspend fun register(
        data: RegisterData
    ): Long

    suspend fun getRegistrationConsoles():
            List<RegistrationConsole>
}
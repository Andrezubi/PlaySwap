package ucb.playswap.feature.auth.data.datasource

import ucb.playswap.feature.auth.data.dto.LoginResponseDto
import ucb.playswap.feature.auth.data.dto.RegisterRequestDto
import ucb.playswap.feature.auth.data.dto.RegisterResponseDto
import ucb.playswap.feature.auth.data.dto.RegistrationConsoleDto

interface AuthRemoteDataSource {
    suspend fun login(email: String, password: String): LoginResponseDto
    suspend fun register(request: RegisterRequestDto): RegisterResponseDto
    suspend fun getRegistrationConsoles(): List<RegistrationConsoleDto>
}

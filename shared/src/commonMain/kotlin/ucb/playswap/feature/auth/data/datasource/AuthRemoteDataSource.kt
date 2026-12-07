package ucb.playswap.feature.auth.data.datasource

import ucb.playswap.feature.auth.data.dto.LoginResponseDto

interface AuthRemoteDataSource {
    suspend fun login(email: String, password: String): LoginResponseDto
}

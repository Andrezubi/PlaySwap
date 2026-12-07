package ucb.playswap.feature.auth.data.service

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ucb.playswap.core.network.apiCall
import ucb.playswap.feature.auth.data.datasource.AuthRemoteDataSource
import ucb.playswap.feature.auth.data.dto.LoginRequestDto
import ucb.playswap.feature.auth.data.dto.LoginResponseDto

class AuthService(
    private val client: HttpClient
) : AuthRemoteDataSource {
    override suspend fun login(email: String, password: String): LoginResponseDto = apiCall {
        client.post("auth/login") {
            setBody(LoginRequestDto(email.trim(), password))
        }.body<LoginResponseDto>()
    }
}

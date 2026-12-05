package ucb.playswap.feature.auth.data.repository

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import kotlinx.serialization.Serializable
import ucb.playswap.core.network.*
import ucb.playswap.feature.auth.domain.repository.AuthRepository

@Serializable private data class Login(val email: String, val password: String)
@Serializable private data class LoginResponse(val token: String)
class AuthRepositoryImpl(private val client: HttpClient, private val session: Session) : AuthRepository {
    override suspend fun login(email: String, pass: String) = apiCall {
        val result = client.post("auth/login") { setBody(Login(email.trim(), pass)) }.body<LoginResponse>()
        session.save(result.token)
    }
}

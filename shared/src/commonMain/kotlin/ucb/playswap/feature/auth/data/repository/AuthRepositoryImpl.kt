package ucb.playswap.feature.auth.data.repository

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import kotlinx.serialization.Serializable
import ucb.playswap.core.network.*
import ucb.playswap.feature.auth.data.dto.RegisterRequestDto
import ucb.playswap.feature.auth.data.dto.RegisterResponseDto
import ucb.playswap.feature.auth.data.dto.RegistrationConsoleDto
import ucb.playswap.feature.auth.domain.model.RegisterData
import ucb.playswap.feature.auth.domain.model.RegistrationConsole
import ucb.playswap.feature.auth.domain.repository.AuthRepository

@Serializable
private data class Login(
    val email: String,
    val password: String
)

@Serializable
private data class LoginResponse(
    val token: String
)

class AuthRepositoryImpl(
    private val client: HttpClient,
    private val session: Session
) : AuthRepository {

    override suspend fun login(
        email: String,
        pass: String
    ) = apiCall {

        val result = client.post("auth/login") {
            setBody(
                Login(
                    email = email.trim(),
                    password = pass
                )
            )
        }.body<LoginResponse>()

        session.save(result.token)
    }

    override suspend fun register(
        data: RegisterData
    ): Long = apiCall {

        val request = RegisterRequestDto(
            username = data.username.trim(),
            name = data.name.trim(),
            lastname = data.lastname.trim(),
            email = data.email.trim(),
            password = data.password,
            biography = data.biography.trim()
                .ifBlank { null },
            latitude = data.location?.latitude,
            longitude = data.location?.longitude,
            consoleIds = data.consoleIds.distinct()
        )

        val response = client.post("auth/register") {
            setBody(request)
        }.body<RegisterResponseDto>()

        response.userId
    }

    override suspend fun getRegistrationConsoles():
            List<RegistrationConsole> = apiCall {

        val response = client.get(
            "auth/consoles"
        ).body<List<RegistrationConsoleDto>>()

        response.map { console ->
            RegistrationConsole(
                id = console.id,
                name = console.name,
                manufacturer = console.manufacturer,
                picture = console.picture
            )
        }
    }
}
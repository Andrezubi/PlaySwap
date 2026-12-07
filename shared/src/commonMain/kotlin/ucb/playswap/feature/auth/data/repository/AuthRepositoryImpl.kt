package ucb.playswap.feature.auth.data.repository

import io.ktor.client.HttpClient
import ucb.playswap.core.network.Session
import ucb.playswap.feature.auth.data.datasource.AuthRemoteDataSource
import ucb.playswap.feature.auth.data.dto.RegisterRequestDto
import ucb.playswap.feature.auth.data.service.AuthService
import ucb.playswap.feature.auth.domain.model.RegisterData
import ucb.playswap.feature.auth.domain.model.RegistrationConsole
import ucb.playswap.feature.auth.domain.repository.AuthRepository

class AuthRepositoryImpl(
    private val remoteDataSource: AuthRemoteDataSource,
    private val session: Session
) : AuthRepository {

    constructor(client: HttpClient, session: Session) : this(AuthService(client), session)

    override suspend fun login(email: String, pass: String) {
        val result = remoteDataSource.login(email, pass)
        session.save(result.token)
    }

    override suspend fun register(data: RegisterData): Long {
        val request = RegisterRequestDto(
            username = data.username.trim(),
            name = data.name.trim(),
            lastname = data.lastname.trim(),
            email = data.email.trim(),
            password = data.password,
            biography = data.biography.trim().ifBlank { null },
            latitude = data.location?.latitude,
            longitude = data.location?.longitude,
            consoleIds = data.consoleIds.distinct()
        )
        return remoteDataSource.register(request).userId
    }

    override suspend fun getRegistrationConsoles(): List<RegistrationConsole> =
        remoteDataSource.getRegistrationConsoles().map { console ->
            RegistrationConsole(
                id = console.id,
                name = console.name,
                manufacturer = console.manufacturer,
                picture = console.picture
            )
        }
}

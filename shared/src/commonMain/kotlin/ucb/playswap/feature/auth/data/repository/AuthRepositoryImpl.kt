package ucb.playswap.feature.auth.data.repository

import io.ktor.client.HttpClient
import ucb.playswap.core.network.Session
import ucb.playswap.feature.auth.data.datasource.AuthRemoteDataSource
import ucb.playswap.feature.auth.data.service.AuthService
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
}

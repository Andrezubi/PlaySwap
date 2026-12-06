package ucb.playswap.feature.auth.domain.repository

interface AuthRepository {
    suspend fun login(email: String, pass: String)
}

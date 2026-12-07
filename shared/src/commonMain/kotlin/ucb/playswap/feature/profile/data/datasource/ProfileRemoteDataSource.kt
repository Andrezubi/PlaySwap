package ucb.playswap.feature.profile.data.datasource

import ucb.playswap.feature.profile.data.dto.ProfileDto

interface ProfileRemoteDataSource {
    suspend fun fetchCurrentProfile(): ProfileDto
}

package ucb.playswap.feature.profile.data

import io.ktor.client.HttpClient
import ucb.playswap.feature.profile.data.datasource.ProfileRemoteDataSource
import ucb.playswap.feature.profile.data.mapper.toDomain
import ucb.playswap.feature.profile.data.service.ProfileService
import ucb.playswap.feature.profile.domain.OwnProfile
import ucb.playswap.feature.profile.domain.ProfileRepository

class RestProfile(
    private val remoteDataSource: ProfileRemoteDataSource
) : ProfileRepository {
    constructor(client: HttpClient) : this(ProfileService(client))

    override suspend fun current(): OwnProfile = remoteDataSource.fetchCurrentProfile().toDomain()
}

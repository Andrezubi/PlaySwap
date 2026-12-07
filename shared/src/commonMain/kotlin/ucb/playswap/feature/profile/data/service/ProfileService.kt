package ucb.playswap.feature.profile.data.service

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import ucb.playswap.core.network.apiCall
import ucb.playswap.feature.profile.data.datasource.ProfileRemoteDataSource
import ucb.playswap.feature.profile.data.dto.ProfileDto

class ProfileService(
    private val client: HttpClient
) : ProfileRemoteDataSource {
    override suspend fun fetchCurrentProfile(): ProfileDto = apiCall {
        client.get("profile").body<ProfileDto>()
    }
}

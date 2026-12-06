package ucb.playswap.feature.profile.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.serialization.Serializable
import ucb.playswap.core.network.apiCall
import ucb.playswap.feature.profile.domain.OwnProfile
import ucb.playswap.feature.profile.domain.ProfileRepository

@Serializable
private data class ProfileDto(val name: String, val rating: Double, val reviewCount: Int, val available: Int,
    val wished: Int, val completed: Int, val consoles: List<String>)

class RestProfile(private val client: HttpClient) : ProfileRepository {
    override suspend fun current() = apiCall {
        val dto = client.get("profile").body<ProfileDto>()
        OwnProfile(dto.name, dto.rating, dto.reviewCount, dto.available, dto.wished, dto.completed, dto.consoles)
    }
}

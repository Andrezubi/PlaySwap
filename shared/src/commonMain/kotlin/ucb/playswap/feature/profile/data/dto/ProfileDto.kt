package ucb.playswap.feature.profile.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class ProfileDto(
    val name: String,
    val rating: Double,
    val reviewCount: Int,
    val available: Int,
    val wished: Int,
    val completed: Int,
    val consoles: List<String>
)

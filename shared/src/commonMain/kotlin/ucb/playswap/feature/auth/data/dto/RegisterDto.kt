package ucb.playswap.feature.auth.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequestDto(
    val username: String,
    val name: String,
    val lastname: String,
    val email: String,
    val password: String,
    val biography: String?,
    val latitude: Double?,
    val longitude: Double?,
    val consoleIds: List<Long>
)

@Serializable
data class RegisterResponseDto(
    val userId: Long
)

@Serializable
data class RegistrationConsoleDto(
    val id: Long,
    val name: String,
    val manufacturer: String,
    val picture: String? = null
)
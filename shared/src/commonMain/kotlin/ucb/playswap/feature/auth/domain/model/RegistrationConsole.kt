package ucb.playswap.feature.auth.domain.model

data class RegistrationConsole(
    val id: Long,
    val name: String,
    val manufacturer: String,
    val picture: String? = null
)
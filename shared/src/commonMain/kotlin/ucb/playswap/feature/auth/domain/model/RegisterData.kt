package ucb.playswap.feature.auth.domain.model

data class RegisterData(
    val username: String,
    val name: String,
    val lastname: String,
    val email: String,
    val password: String,
    val biography: String = "",
    val location: GeoLocation? = null,
    val consoleIds: List<Long> = emptyList()
)
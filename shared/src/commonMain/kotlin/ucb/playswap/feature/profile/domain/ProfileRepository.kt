package ucb.playswap.feature.profile.domain

data class OwnProfile(val name: String, val rating: Double, val reviewCount: Int, val available: Int,
    val wished: Int, val completed: Int, val consoles: List<String>)

fun interface ProfileRepository {
    suspend fun current(): OwnProfile
}

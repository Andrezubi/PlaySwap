package ucb.playswap.core.config

data class AppParameters(
    val durationOptions: List<Int> = listOf(7, 14, 30),
    val defaultDuration: Int = 14,
    val maxCustomDuration: Int = 90,
    val distanceOptions: List<Double> = listOf(1.0, 5.0, 10.0),
    val defaultDistance: Double = 5.0,
    val chatPollSeconds: Int = 5
)

fun interface RemoteConfigRepository {
    suspend fun fetch(): AppParameters
}

object CompiledConfig : RemoteConfigRepository {
    val defaults = AppParameters()
    override suspend fun fetch() = defaults
}

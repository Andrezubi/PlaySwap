package ucb.playswap.feature.game.domain.repository

interface GameImageRepository {
    suspend fun resolveImageBytes(pictureKey: String?, title: String? = null): ByteArray?
}

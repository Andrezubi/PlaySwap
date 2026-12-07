package ucb.playswap.feature.auth.domain.model

data class GeoLocation(
    val latitude: Double,
    val longitude: Double
) {
    fun isValid(): Boolean {
        return latitude.isFinite() &&
                longitude.isFinite() &&
                latitude in -90.0..90.0 &&
                longitude in -180.0..180.0
    }
}
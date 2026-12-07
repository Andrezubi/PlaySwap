package ucb.playswap.feature.profile.data.mapper

import ucb.playswap.feature.profile.data.dto.ProfileDto
import ucb.playswap.feature.profile.domain.OwnProfile

internal fun ProfileDto.toDomain(): OwnProfile = OwnProfile(
    name = name,
    rating = rating,
    reviewCount = reviewCount,
    available = available,
    wished = wished,
    completed = completed,
    consoles = consoles
)

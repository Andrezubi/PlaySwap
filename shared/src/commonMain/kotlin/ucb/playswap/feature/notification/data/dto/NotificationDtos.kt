package ucb.playswap.feature.notification.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class NotificationDto(
    val id: Long,
    val type: String,
    val isRead: Boolean,
    val referenceId: Long? = null
)

@Serializable
data class NotificationPageDto(
    val items: List<NotificationDto>,
    val totalCount: Int
)

@Serializable
data class UnreadCountDto(
    val count: Int
)

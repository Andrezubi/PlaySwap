package ucb.playswap.feature.notification.domain

data class NotificationItem(val id: Long, val type: String, val read: Boolean)
data class NotificationPage(val items: List<NotificationItem>, val totalCount: Int)

interface NotificationRepository {
    suspend fun page(number: Int): NotificationPage
    suspend fun markRead(id: Long)
}

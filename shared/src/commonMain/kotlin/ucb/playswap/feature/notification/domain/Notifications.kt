package ucb.playswap.feature.notification.domain

data class NotificationItem(val id: Long, val type: String, val read: Boolean, val referenceId: Long? = null)
data class NotificationPage(val items: List<NotificationItem>, val totalCount: Int)

interface NotificationRepository {
    suspend fun page(number: Int): NotificationPage
    suspend fun unreadCount(): Int
    suspend fun markRead(id: Long)
}

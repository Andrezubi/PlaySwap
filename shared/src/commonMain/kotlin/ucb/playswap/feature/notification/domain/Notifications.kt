package ucb.playswap.feature.notification.domain

data class NotificationItem(val id: Long, val type: String, val read: Boolean, val referenceId: Long? = null)
data class NotificationPage(val items: List<NotificationItem>, val totalCount: Int)

interface NotificationRepository {
    suspend fun page(number: Int): NotificationPage
    suspend fun unreadCount(): Int
    suspend fun markRead(id: Long)
}

object NotificationFilter {
    fun unseenUnread(items: List<NotificationItem>, lastNotifiedId: Long, limit: Int = 3): List<NotificationItem> =
        items.filter { !it.read && it.id > lastNotifiedId }
            .sortedBy { it.id }
            .takeLast(limit)

    fun maxId(items: List<NotificationItem>, currentMax: Long): Long =
        maxOf(currentMax, items.maxOfOrNull { it.id } ?: currentMax)
}

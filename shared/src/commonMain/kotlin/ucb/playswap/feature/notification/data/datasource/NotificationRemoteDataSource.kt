package ucb.playswap.feature.notification.data.datasource

import ucb.playswap.feature.notification.data.dto.NotificationPageDto

interface NotificationRemoteDataSource {
    suspend fun fetchPage(number: Int): NotificationPageDto
    suspend fun fetchUnreadCount(): Int
    suspend fun markRead(id: Long)
}

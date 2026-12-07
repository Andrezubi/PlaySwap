package ucb.playswap.feature.notification.data

import io.ktor.client.HttpClient
import ucb.playswap.feature.notification.data.datasource.NotificationRemoteDataSource
import ucb.playswap.feature.notification.data.mapper.toDomain
import ucb.playswap.feature.notification.data.service.NotificationService
import ucb.playswap.feature.notification.domain.NotificationPage
import ucb.playswap.feature.notification.domain.NotificationRepository

class RestNotifications(
    private val remoteDataSource: NotificationRemoteDataSource
) : NotificationRepository {

    constructor(client: HttpClient) : this(NotificationService(client))

    override suspend fun page(number: Int): NotificationPage =
        remoteDataSource.fetchPage(number).toDomain()

    override suspend fun unreadCount(): Int =
        remoteDataSource.fetchUnreadCount()

    override suspend fun markRead(id: Long) {
        remoteDataSource.markRead(id)
    }
}

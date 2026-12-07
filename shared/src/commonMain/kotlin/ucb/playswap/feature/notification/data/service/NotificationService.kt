package ucb.playswap.feature.notification.data.service

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import ucb.playswap.core.network.apiCall
import ucb.playswap.feature.notification.data.datasource.NotificationRemoteDataSource
import ucb.playswap.feature.notification.data.dto.NotificationPageDto
import ucb.playswap.feature.notification.data.dto.UnreadCountDto

class NotificationService(
    private val client: HttpClient
) : NotificationRemoteDataSource {
    override suspend fun fetchPage(number: Int): NotificationPageDto = apiCall {
        client.get("notifications") { parameter("page", number) }.body<NotificationPageDto>()
    }

    override suspend fun fetchUnreadCount(): Int = apiCall {
        client.get("notifications/unread-count").body<UnreadCountDto>().count
    }

    override suspend fun markRead(id: Long) {
        apiCall { client.post("notifications/$id/read") }
    }
}

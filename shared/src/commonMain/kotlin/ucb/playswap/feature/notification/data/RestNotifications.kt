package ucb.playswap.feature.notification.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import kotlinx.serialization.Serializable
import ucb.playswap.core.network.apiCall
import ucb.playswap.feature.notification.domain.*

@Serializable
private data class NotificationDto(val id: Long, val type: String, val isRead: Boolean, val referenceId: Long? = null)

@Serializable
private data class NotificationPageDto(val items: List<NotificationDto>, val totalCount: Int)

@Serializable
private data class UnreadCountDto(val count: Int)

class RestNotifications(private val client: HttpClient) : NotificationRepository {
    override suspend fun page(number: Int): NotificationPage = apiCall {
        val page = client.get("notifications") { parameter("page", number) }.body<NotificationPageDto>()
        NotificationPage(page.items.map { NotificationItem(it.id, it.type, it.isRead, it.referenceId) }, page.totalCount)
    }

    override suspend fun unreadCount(): Int = apiCall {
        client.get("notifications/unread-count").body<UnreadCountDto>().count
    }

    override suspend fun markRead(id: Long) {
        apiCall { client.post("notifications/$id/read") }
    }
}

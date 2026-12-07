package ucb.playswap.feature.notification.presentation.viewmodel

import ucb.playswap.core.network.Failure
import ucb.playswap.feature.notification.domain.NotificationItem

data class NotificationState(
    val items: List<NotificationItem> = emptyList(),
    val nextPage: Int = 1,
    val hasMore: Boolean = true,
    val busy: Boolean = false,
    val error: Failure? = null
)

sealed interface NotificationEvent {
    data object OnLoadMore : NotificationEvent
    data class OnMarkRead(val id: Long) : NotificationEvent
    data class OnNotificationClicked(val item: NotificationItem) : NotificationEvent
}

sealed interface NotificationEffect {
    data class OpenConversation(val conversationId: Long) : NotificationEffect
}

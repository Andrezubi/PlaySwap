package ucb.playswap.feature.notification.domain.usecase

import ucb.playswap.feature.notification.domain.NotificationPage
import ucb.playswap.feature.notification.domain.NotificationRepository

class GetNotificationsPageUseCase(
    private val repository: NotificationRepository
) {
    suspend operator fun invoke(pageNumber: Int): NotificationPage = repository.page(pageNumber)
}

class GetUnreadNotificationsCountUseCase(
    private val repository: NotificationRepository
) {
    suspend operator fun invoke(): Int = repository.unreadCount()
}

class MarkNotificationReadUseCase(
    private val repository: NotificationRepository
) {
    suspend operator fun invoke(id: Long) = repository.markRead(id)
}

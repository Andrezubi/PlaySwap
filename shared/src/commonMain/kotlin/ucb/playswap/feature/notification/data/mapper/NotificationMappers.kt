package ucb.playswap.feature.notification.data.mapper

import ucb.playswap.feature.notification.data.dto.NotificationDto
import ucb.playswap.feature.notification.data.dto.NotificationPageDto
import ucb.playswap.feature.notification.domain.NotificationItem
import ucb.playswap.feature.notification.domain.NotificationPage

internal fun NotificationDto.toDomain(): NotificationItem = NotificationItem(
    id = id,
    type = type,
    read = isRead,
    referenceId = referenceId
)

internal fun NotificationPageDto.toDomain(): NotificationPage = NotificationPage(
    items = items.map { it.toDomain() },
    totalCount = totalCount
)

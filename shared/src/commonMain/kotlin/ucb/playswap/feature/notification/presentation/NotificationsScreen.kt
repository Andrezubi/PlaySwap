package ucb.playswap.feature.notification.presentation

import androidx.compose.runtime.Composable
import org.koin.compose.viewmodel.koinViewModel

typealias NotificationState = ucb.playswap.feature.notification.presentation.viewmodel.NotificationState
typealias NotificationViewModel = ucb.playswap.feature.notification.presentation.viewmodel.NotificationViewModel

@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    vm: NotificationViewModel = koinViewModel(),
    onOpenConversation: (Long) -> Unit = {}
) {
    ucb.playswap.feature.notification.presentation.screen.NotificationsScreen(
        onBack = onBack,
        vm = vm,
        onOpenConversation = onOpenConversation
    )
}

package ucb.playswap

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue
import ucb.playswap.core.theme.PlaySwapTheme
import ucb.playswap.feature.notification.domain.*
import ucb.playswap.feature.notification.presentation.*

class NotificationUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun markingReadAndReopeningLoadsTheReadItem() {
        var read = false
        var pageRequests = 0
        val repo = object : NotificationRepository {
            override suspend fun unreadCount() = 1
            override suspend fun page(number: Int): NotificationPage {
                pageRequests++
                return NotificationPage(listOf(NotificationItem(9, "ExchangeAccepted", read)), 1)
            }
            override suspend fun markRead(id: Long) { read = id == 9L }
        }
        val instance = mutableIntStateOf(0)
        compose.setContent {
            key(instance.intValue) {
                val vm = remember { NotificationViewModel(repo) }
                PlaySwapTheme { NotificationsScreen({}, vm) }
            }
        }
        compose.onNodeWithTag("inbox.read.9").performClick()
        compose.onNodeWithTag("inbox.read.9").assertDoesNotExist()
        compose.runOnIdle { instance.intValue++ }
        compose.onNodeWithTag("inbox.item.9").assertIsDisplayed()
        compose.onNodeWithTag("inbox.read.9").assertDoesNotExist()
        compose.runOnIdle { assertTrue(read && pageRequests == 2) }
    }
}

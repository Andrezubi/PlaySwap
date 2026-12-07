package ucb.playswap

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test
import ucb.playswap.core.config.CompiledConfig
import ucb.playswap.core.network.*
import ucb.playswap.core.theme.PlaySwapTheme
import ucb.playswap.feature.chat.domain.model.*
import ucb.playswap.feature.chat.domain.repository.ChatRepository
import ucb.playswap.feature.chat.presentation.screen.ChatScreen
import ucb.playswap.feature.chat.presentation.viewmodel.ChatViewModel

class ChatUiTest {
    @get:Rule val compose = createComposeRule()
    private fun show(failed: Boolean) {
        val repository = object : ChatRepository {
            override suspend fun conversations(page: Int, exchangeId: Long?) = ConversationPage(emptyList(), 0)
            override suspend fun conversation(id: Long) = Conversation(id, 2, "Participant B", null, 0)
            override suspend fun direct(userId: Long) = conversation(7)
            override suspend fun messages(id: Long, before: Long?) = MessagePage(emptyList(), false)
            override suspend fun read(id: Long, through: Long) = Unit
            override suspend fun send(id: Long, content: String): ChatMessageModel {
                if (failed) throw ApiFailure(Failure.Network)
                return ChatMessageModel(1, content, "2026-12-06T12:00:00Z", false, true)
            }
        }
        val vm = ChatViewModel(repository, CompiledConfig)
        compose.setContent { PlaySwapTheme {
            ChatScreen({}, {}, {}, {}, {}, {}, peerId = 2, vm = vm)
        } }
        compose.waitUntil(5000) { vm.state.value.conversation != null }
        compose.onNodeWithTag("chat.send").assertIsNotEnabled()
        compose.onNodeWithTag("chat.draft").performTextInput("Hola desde UI")
        compose.onNodeWithTag("chat.send").assertIsEnabled().performClick()
    }
    @Test fun successfulSendDisplaysMessageAndClearsDraft() {
        show(false)
        compose.onNodeWithTag("chat.draft").assert(SemanticsMatcher.expectValue(
            androidx.compose.ui.semantics.SemanticsProperties.EditableText, androidx.compose.ui.text.AnnotatedString("")))
        compose.onNodeWithText("Hola desde UI").assertIsDisplayed()
    }
    @Test fun failedSendPreservesDraftForRetry() {
        show(true)
        compose.waitUntil(5000) { compose.onAllNodesWithTag("chat.error").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("chat.error").assertIsDisplayed()
        compose.onNodeWithTag("chat.draft").assertTextContains("Hola desde UI")
        compose.onNodeWithTag("chat.send").assertIsEnabled()
    }
}

package ucb.playswap.feature.chat.presentation.state

import ucb.playswap.core.network.Failure
import ucb.playswap.feature.chat.domain.model.ChatMessageModel
import ucb.playswap.feature.chat.domain.model.Conversation

data class ChatState(
    val conversation: Conversation? = null,
    val messages: List<ChatMessageModel> = emptyList(),
    val draft: String = "",
    val loading: Boolean = false,
    val sending: Boolean = false,
    val loadingHistory: Boolean = false,
    val hasOlder: Boolean = false,
    val error: Failure? = null,
    val sendError: Failure? = null
)

sealed interface ChatEvent {
    data class OnDraftChanged(val value: String) : ChatEvent
    data object OnSend : ChatEvent
    data object OnLoadOlder : ChatEvent
    data class OnRelatedExchanges(val counterpartId: Long) : ChatEvent
    data object OnBack : ChatEvent
}

sealed interface ChatEffect {
    data object Sent : ChatEffect
    data class NavigateToRelatedExchanges(val counterpartId: Long) : ChatEffect
    data object NavigateBack : ChatEffect
}

data class ConversationsState(
    val items: List<Conversation> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = true,
    val busy: Boolean = false,
    val error: Failure? = null
)

sealed interface ConversationsEvent {
    data class OnLoad(val reset: Boolean = false) : ConversationsEvent
    data class OnOpenConversation(val id: Long) : ConversationsEvent
    data object OnNewChat : ConversationsEvent
    data object OnBack : ConversationsEvent
}

sealed interface ConversationsEffect {
    data class NavigateToConversation(val id: Long) : ConversationsEffect
    data object NavigateToNewChat : ConversationsEffect
    data object NavigateBack : ConversationsEffect
}

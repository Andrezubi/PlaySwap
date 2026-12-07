package ucb.playswap.feature.chat.presentation.state

import ucb.playswap.core.network.Failure
import ucb.playswap.feature.chat.domain.model.*

data class ChatState(val conversation: Conversation? = null, val messages: List<ChatMessageModel> = emptyList(),
    val draft: String = "", val loading: Boolean = false, val sending: Boolean = false, val loadingHistory: Boolean = false,
    val hasOlder: Boolean = false, val error: Failure? = null, val sendError: Failure? = null)
sealed interface ChatEffect { data object Sent : ChatEffect }
data class ConversationsState(val items: List<Conversation> = emptyList(), val page: Int = 1,
    val hasMore: Boolean = true, val busy: Boolean = false, val error: Failure? = null)

package ucb.playswap.feature.chat.domain.model

data class Conversation(val id: Long, val counterpartId: Long, val counterpartName: String,
    val exchangeId: Long?, val unreadCount: Int,
    val myTitles: List<String> = emptyList(), val otherTitles: List<String> = emptyList(),
    val lastMessage: String? = null, val lastMessageIsMine: Boolean = false)
data class ChatMessageModel(val id: Long, val content: String, val sentAt: String, val isRead: Boolean, val isMine: Boolean)
data class ConversationPage(val items: List<Conversation>, val totalCount: Int)
data class MessagePage(val items: List<ChatMessageModel>, val hasMore: Boolean)

object ChatRules {
    const val maxLength = 4000
    fun valid(content: String) = content.trim().length in 1..maxLength
}

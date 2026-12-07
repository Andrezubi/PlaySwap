package ucb.playswap.feature.chat.data.dto

import kotlinx.serialization.Serializable

@Serializable data class ConversationDto(val id: Long, val counterpartId: Long, val counterpartName: String,
    val exchangeId: Long? = null, val unreadCount: Int,
    val myTitles: List<String> = emptyList(), val otherTitles: List<String> = emptyList(),
    val lastMessage: String? = null, val lastMessageIsMine: Boolean = false)
@Serializable data class MessageDto(val id: Long, val content: String, val sentAt: String,
    val isRead: Boolean, val isMine: Boolean)
@Serializable data class ConversationsDto(val items: List<ConversationDto>, val totalCount: Int)
@Serializable data class MessagesDto(val items: List<MessageDto>, val hasMore: Boolean)
@Serializable data class DirectDto(val userId: Long)
@Serializable data class SendDto(val content: String)
@Serializable data class ReadDto(val throughMessageId: Long)

package ucb.playswap.feature.chat.data.datasource

import ucb.playswap.feature.chat.data.dto.ConversationDto
import ucb.playswap.feature.chat.data.dto.ConversationsDto
import ucb.playswap.feature.chat.data.dto.MessageDto
import ucb.playswap.feature.chat.data.dto.MessagesDto

interface ChatRemoteDataSource {
    suspend fun fetchConversations(page: Int, exchangeId: Long?): ConversationsDto
    suspend fun fetchConversation(id: Long): ConversationDto
    suspend fun createOrFetchDirect(userId: Long): ConversationDto
    suspend fun fetchMessages(id: Long, before: Long?): MessagesDto
    suspend fun sendMessage(id: Long, content: String): MessageDto
    suspend fun markRead(id: Long, through: Long)
}

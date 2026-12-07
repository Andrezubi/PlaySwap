package ucb.playswap.feature.chat.domain.repository

import ucb.playswap.feature.chat.domain.model.*

interface ChatRepository {
    suspend fun conversations(page: Int, exchangeId: Long? = null): ConversationPage
    suspend fun conversation(id: Long): Conversation
    suspend fun direct(userId: Long): Conversation
    suspend fun messages(id: Long, before: Long? = null): MessagePage
    suspend fun send(id: Long, content: String): ChatMessageModel
    suspend fun read(id: Long, through: Long)
}

package ucb.playswap.feature.chat.domain.usecase

import ucb.playswap.feature.chat.domain.model.ChatMessageModel
import ucb.playswap.feature.chat.domain.model.Conversation
import ucb.playswap.feature.chat.domain.model.ConversationPage
import ucb.playswap.feature.chat.domain.model.MessagePage
import ucb.playswap.feature.chat.domain.repository.ChatRepository

class GetConversationsPageUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(page: Int, exchangeId: Long? = null): ConversationPage =
        repository.conversations(page, exchangeId)
}

class GetConversationUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(id: Long): Conversation = repository.conversation(id)
}

class GetOrCreateDirectConversationUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(userId: Long): Conversation = repository.direct(userId)
}

class GetMessagesPageUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(id: Long, before: Long? = null): MessagePage =
        repository.messages(id, before)
}

class SendMessageUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(id: Long, content: String): ChatMessageModel =
        repository.send(id, content)
}

class MarkConversationReadUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(id: Long, through: Long) = repository.read(id, through)
}

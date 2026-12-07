package ucb.playswap.feature.chat.data.repository

import io.ktor.client.HttpClient
import ucb.playswap.feature.chat.data.datasource.ChatRemoteDataSource
import ucb.playswap.feature.chat.data.mapper.domain
import ucb.playswap.feature.chat.data.service.ChatService
import ucb.playswap.feature.chat.domain.model.ChatMessageModel
import ucb.playswap.feature.chat.domain.model.Conversation
import ucb.playswap.feature.chat.domain.model.ConversationPage
import ucb.playswap.feature.chat.domain.model.MessagePage
import ucb.playswap.feature.chat.domain.repository.ChatRepository

class RestChat(
    private val remoteDataSource: ChatRemoteDataSource
) : ChatRepository {

    constructor(client: HttpClient) : this(ChatService(client))

    override suspend fun conversations(page: Int, exchangeId: Long?): ConversationPage {
        val dto = remoteDataSource.fetchConversations(page, exchangeId)
        return ConversationPage(dto.items.map { it.domain() }, dto.totalCount)
    }

    override suspend fun conversation(id: Long): Conversation =
        remoteDataSource.fetchConversation(id).domain()

    override suspend fun direct(userId: Long): Conversation =
        remoteDataSource.createOrFetchDirect(userId).domain()

    override suspend fun messages(id: Long, before: Long?): MessagePage {
        val dto = remoteDataSource.fetchMessages(id, before)
        return MessagePage(dto.items.map { it.domain() }, dto.hasMore)
    }

    override suspend fun send(id: Long, content: String): ChatMessageModel =
        remoteDataSource.sendMessage(id, content).domain()

    override suspend fun read(id: Long, through: Long) {
        remoteDataSource.markRead(id, through)
    }
}

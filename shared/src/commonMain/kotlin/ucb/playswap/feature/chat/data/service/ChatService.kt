package ucb.playswap.feature.chat.data.service

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ucb.playswap.core.network.apiCall
import ucb.playswap.feature.chat.data.datasource.ChatRemoteDataSource
import ucb.playswap.feature.chat.data.dto.ConversationDto
import ucb.playswap.feature.chat.data.dto.ConversationsDto
import ucb.playswap.feature.chat.data.dto.DirectDto
import ucb.playswap.feature.chat.data.dto.MessageDto
import ucb.playswap.feature.chat.data.dto.MessagesDto
import ucb.playswap.feature.chat.data.dto.ReadDto
import ucb.playswap.feature.chat.data.dto.SendDto

class ChatService(
    private val client: HttpClient
) : ChatRemoteDataSource {

    override suspend fun fetchConversations(page: Int, exchangeId: Long?): ConversationsDto = apiCall {
        client.get("conversations") {
            parameter("page", page)
            exchangeId?.let { parameter("exchangeId", it) }
        }.body<ConversationsDto>()
    }

    override suspend fun fetchConversation(id: Long): ConversationDto = apiCall {
        client.get("conversations/$id").body<ConversationDto>()
    }

    override suspend fun createOrFetchDirect(userId: Long): ConversationDto = apiCall {
        client.post("conversations/direct") { setBody(DirectDto(userId)) }.body<ConversationDto>()
    }

    override suspend fun fetchMessages(id: Long, before: Long?): MessagesDto = apiCall {
        client.get("conversations/$id/messages") {
            parameter("limit", 50)
            before?.let { parameter("beforeMessageId", it) }
        }.body<MessagesDto>()
    }

    override suspend fun sendMessage(id: Long, content: String): MessageDto = apiCall {
        client.post("conversations/$id/messages") { setBody(SendDto(content.trim())) }.body<MessageDto>()
    }

    override suspend fun markRead(id: Long, through: Long) {
        apiCall {
            client.post("conversations/$id/read") { setBody(ReadDto(through)) }
        }
    }
}

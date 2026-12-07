package ucb.playswap.feature.chat.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import ucb.playswap.core.network.apiCall
import ucb.playswap.feature.chat.data.dto.*
import ucb.playswap.feature.chat.data.mapper.domain
import ucb.playswap.feature.chat.domain.model.*
import ucb.playswap.feature.chat.domain.repository.ChatRepository

class RestChat(private val client: HttpClient) : ChatRepository {
    override suspend fun conversations(page: Int, exchangeId: Long?) = apiCall {
        val dto = client.get("conversations") {
            parameter("page", page)
            exchangeId?.let { parameter("exchangeId", it) }
        }.body<ConversationsDto>()
        ConversationPage(dto.items.map { it.domain() }, dto.totalCount)
    }
    override suspend fun conversation(id: Long) = apiCall { client.get("conversations/$id").body<ConversationDto>().domain() }
    override suspend fun direct(userId: Long) = apiCall {
        client.post("conversations/direct") { setBody(DirectDto(userId)) }.body<ConversationDto>().domain()
    }
    override suspend fun messages(id: Long, before: Long?) = apiCall {
        val dto = client.get("conversations/$id/messages") {
            parameter("limit", 50)
            before?.let { parameter("beforeMessageId", it) }
        }.body<MessagesDto>()
        MessagePage(dto.items.map { it.domain() }, dto.hasMore)
    }
    override suspend fun send(id: Long, content: String) = apiCall {
        client.post("conversations/$id/messages") { setBody(SendDto(content.trim())) }.body<MessageDto>().domain()
    }
    override suspend fun read(id: Long, through: Long) { apiCall {
        client.post("conversations/$id/read") { setBody(ReadDto(through)) }
    } }
}

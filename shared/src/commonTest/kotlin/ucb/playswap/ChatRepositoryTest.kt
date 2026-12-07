package ucb.playswap

import io.ktor.client.engine.mock.*
import io.ktor.http.*
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlin.test.*
import ucb.playswap.core.network.*
import ucb.playswap.feature.chat.data.repository.RestChat

class ChatRepositoryTest {
    @Test fun authenticatedDtosCursorSendAndReadUseTheConversationId() = runTest {
        val session = Session(object : SessionStorage {
            override suspend fun read() = "chat-session"
            override suspend fun write(token: String?) = Unit
        })
        session.restore()
        val json = headersOf(HttpHeaders.ContentType, "application/json")
        val engine = MockEngine { request ->
            assertEquals("Bearer chat-session", request.headers[HttpHeaders.Authorization])
            when (request.url.encodedPath) {
                "/conversations" -> respond("""{"totalCount":1,"items":[{"id":8,"counterpartId":2,"counterpartName":"B",
                    "exchangeId":3,"unreadCount":0,"myTitles":["A","C"],"otherTitles":["B"],"lastMessage":"hello","lastMessageIsMine":true}]}""", headers = json)
                "/conversations/direct" -> {
                    assertEquals("{\"userId\":2}", (request.body as TextContent).text)
                    respond("""{"id":7,"counterpartId":2,"counterpartName":"B","exchangeId":null,"unreadCount":1}""", headers = json)
                }
                "/conversations/7/messages" -> {
                    if (request.method == HttpMethod.Get) {
                        assertEquals("10", request.url.parameters["beforeMessageId"])
                        assertEquals("50", request.url.parameters["limit"])
                        respond("""{"items":[{"id":9,"content":"hello","sentAt":"2026-12-06T12:00:00Z","isRead":false,"isMine":false}],"hasMore":true}""", headers = json)
                    } else {
                        assertEquals("{\"content\":\"reply\"}", (request.body as TextContent).text)
                        respond("""{"id":11,"content":"reply","sentAt":"2026-12-06T12:01:00Z","isRead":false,"isMine":true}""", HttpStatusCode.Created, json)
                    }
                }
                "/conversations/7/read" -> {
                    assertEquals("{\"throughMessageId\":9}", (request.body as TextContent).text)
                    respond("", HttpStatusCode.NoContent)
                }
                else -> respond("", HttpStatusCode.NotFound)
            }
        }
        createHttpClient(ApiEndpoint("https://unit.test/"), session, engine).use {
            val repository = RestChat(it)
            val linked = repository.conversations(1).items.single()
            assertEquals(listOf("A", "C"), linked.myTitles)
            assertEquals(listOf("B"), linked.otherTitles)
            assertEquals("hello", linked.lastMessage)
            assertTrue(linked.lastMessageIsMine)
            val direct = repository.direct(2)
            assertNull(direct.lastMessage)
            assertEquals("B", direct.counterpartName)
            val page = repository.messages(7, 10)
            assertEquals(9L, page.items.single().id)
            assertTrue(page.hasMore)
            assertTrue(repository.send(7, " reply ").isMine)
            repository.read(7, 9)
            assertEquals(Failure.Missing, assertFailsWith<ApiFailure> { repository.conversation(8) }.reason)
        }
    }
}

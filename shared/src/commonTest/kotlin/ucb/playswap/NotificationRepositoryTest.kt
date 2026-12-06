package ucb.playswap

import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*
import ucb.playswap.core.network.*
import ucb.playswap.feature.notification.data.RestNotifications
import ucb.playswap.feature.notification.domain.NotificationItem

class NotificationRepositoryTest {
    @Test fun inboxUsesAuthenticatedPageAndRequeriesReadState() = runTest {
        val session = Session(object : SessionStorage {
            override suspend fun read() = "test-session"
            override suspend fun write(token: String?) = Unit
        })
        session.restore()
        var read = false
        val engine = MockEngine { request ->
            assertEquals("Bearer test-session", request.headers[HttpHeaders.Authorization])
            when (request.url.encodedPath) {
                "/notifications" -> {
                    assertEquals("1", request.url.parameters["page"])
                    respond("""{"items":[{"id":9,"type":"ExchangeProposed","isRead":$read}],"totalCount":1}""",
                        headers = headersOf(HttpHeaders.ContentType, "application/json"))
                }
                "/notifications/9/read" -> {
                    assertEquals(HttpMethod.Post, request.method)
                    read = true
                    respond("", HttpStatusCode.NoContent)
                }
                else -> respond("", HttpStatusCode.NotFound)
            }
        }
        createHttpClient(ApiEndpoint("https://unit.test/"), session, engine).use { client ->
            val inbox = RestNotifications(client)
            assertEquals(NotificationItem(9, "ExchangeProposed", false), inbox.page(1).items.single())
            inbox.markRead(9)
            assertTrue(RestNotifications(client).page(1).items.single().read)
            assertEquals(Failure.Missing, assertFailsWith<ApiFailure> { inbox.markRead(10) }.reason)
        }
    }
}

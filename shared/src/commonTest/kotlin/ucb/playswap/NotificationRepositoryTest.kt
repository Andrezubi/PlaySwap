package ucb.playswap

import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*
import ucb.playswap.core.network.*
import ucb.playswap.feature.notification.data.RestNotifications
import ucb.playswap.feature.notification.domain.NotificationFilter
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

    @Test fun unseenUnreadFiltersAndCapsNotifications() {
        val items = listOf(
            NotificationItem(10, "ExchangeProposed", read = false),
            NotificationItem(9, "ExchangeAccepted", read = true),
            NotificationItem(8, "NewMessage", read = false),
            NotificationItem(7, "ExchangeProposed", read = false),
            NotificationItem(6, "NewMessage", read = false),
            NotificationItem(4, "ExchangeProposed", read = false)
        )
        val unseen = NotificationFilter.unseenUnread(items, lastNotifiedId = 5L)
        assertEquals(listOf(7L, 8L, 10L), unseen.map { it.id })
        assertEquals(10L, NotificationFilter.maxId(items, 5L))
    }

    @Test fun fallsBackToLocalBackendWhenNgrokTunnelIsOffline() = runTest {
        val session = Session(object : SessionStorage {
            override suspend fun read() = "test-session"
            override suspend fun write(token: String?) = Unit
        })
        session.restore()
        val seenHosts = mutableListOf<String>()
        val engine = MockEngine { request ->
            seenHosts += request.url.host
            if (request.url.host == "vertical-bucket-oxymoron.ngrok-free.dev") {
                assertEquals("true", request.headers["ngrok-skip-browser-warning"])
                respond("", HttpStatusCode.BadGateway, headersOf("ngrok-error-code", "ERR_NGROK_3200"))
            } else {
                respond("""{"items":[{"id":1,"type":"NewMessage","isRead":false}],"totalCount":1}""",
                    headers = headersOf(HttpHeaders.ContentType, "application/json"))
            }
        }
        val endpoint = ApiEndpoint(
            url = "https://vertical-bucket-oxymoron.ngrok-free.dev/",
            fallbackUrl = "http://127.0.0.1:5080/"
        )
        createHttpClient(endpoint, session, engine).use { client ->
            val page = RestNotifications(client).page(1)
            assertEquals(1, page.items.size)
            assertEquals(listOf("vertical-bucket-oxymoron.ngrok-free.dev", "127.0.0.1"), seenHosts)
        }
    }
}

package ucb.playswap

import io.ktor.client.engine.mock.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.http.content.*
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import kotlin.test.*
import ucb.playswap.core.network.*
import ucb.playswap.feature.auth.data.repository.AuthRepositoryImpl
import ucb.playswap.feature.exchange.data.repository.RestExchanges
import ucb.playswap.feature.exchange.domain.model.Proposal

class ExchangeApiTest {
    private class Storage : SessionStorage {
        private var value: String? = null
        override suspend fun read() = value
        override suspend fun write(token: String?) { value = token }
    }
    private val headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    @Test fun loginThenProposalUsesPersistedSessionAndPhysicalCopyIds() = runTest {
        val store = Storage()
        val session = Session(store)
        val handler = MockEngine { req ->
            when (req.url.encodedPath) {
                "/auth/login" -> {
                    assertNull(req.headers[HttpHeaders.Authorization])
                    respond("""{"token":"test-session","userId":1}""", HttpStatusCode.OK, headers)
                }
                "/exchanges" -> {
                    assertEquals("Bearer test-session", req.headers[HttpHeaders.Authorization])
                    val json = Json.parseToJsonElement((req.body as TextContent).text).jsonObject
                    assertEquals("2", json["receiverUserId"].toString())
                    assertEquals("[11]", json["offeredCopyIds"].toString())
                    assertEquals("[22]", json["requestedCopyIds"].toString())
                    assertNull(json["proposerUserId"])
                    respond("""{"id":4}""", HttpStatusCode.Created, headers)
                }
                else -> error(req.url.encodedPath)
            }
        }
        createHttpClient(ApiEndpoint("https://unit.test/"), session, handler).use { client ->
            AuthRepositoryImpl(client, session).login("a@example.test", "test")
            RestExchanges(client).propose(Proposal(2, listOf(11), listOf(22), 14))
        }
        val restored = Session(store)
        restored.restore()
        assertEquals("test-session", restored.token.value)
    }

    @Test fun decisionsUseTheSessionAndReadBackMyReturnMarker() = runTest {
        val session = Session(Storage()).apply { save("participant") }
        val paths = mutableListOf<String>()
        val handler = MockEngine { request ->
            assertEquals("Bearer participant", request.headers[HttpHeaders.Authorization])
            paths += request.url.encodedPath
            if (request.method == HttpMethod.Post) {
                assertTrue(request.body is OutgoingContent.NoContent)
                respond("", HttpStatusCode.NoContent)
            } else respond("""{"page":1,"pageSize":20,"totalCount":1,"items":[{"id":4,"status":"Accepted",
                "counterpart":"Sofia","offeredTitles":["A"],"requestedTitles":["B"],"canAccept":false,"returnConfirmedByMe":true}]}""",
                headers = headers)
        }
        createHttpClient(ApiEndpoint("https://unit.test/"), session, handler).use {
            val repository = RestExchanges(it)
            repository.reject(3)
            repository.confirmReturn(4)
            assertTrue(repository.exchanges("active").single().returnConfirmedByMe)
            assertEquals(listOf("/exchanges/3/reject", "/exchanges/4/confirm-return", "/exchanges"), paths)
        }
    }

    @Test fun expiredSessionIsClearedOnProtectedRequest() = runTest {
        val session = Session(Storage()).apply { save("expired") }
        val handler = MockEngine { respond("", HttpStatusCode.Unauthorized, headers) }
        createHttpClient(ApiEndpoint("https://unit.test/"), session, handler).use { client ->
            val failure = assertFailsWith<ApiFailure> { RestExchanges(client).exchanges("active") }
            assertEquals(Failure.Unauthorized, failure.reason)
            assertNull(session.token.value)
        }
    }

    @Test fun matchesAndComparisonParseMatchTypeAndTheirCopies() = runTest {
        val session = Session(Storage()).apply { save("token") }
        val handler = MockEngine { request ->
            when (request.url.encodedPath) {
                "/copies" -> {
                    assertEquals("matches", request.url.parameters["scope"])
                    respond(
                        """{"page":1,"pageSize":20,"totalCount":1,"items":[{"id":22,"ownerId":2,"ownerName":"Sofia","gameId":2,"title":"Elden Ring","console":"PS5","matchType":"Total"}]}""",
                        HttpStatusCode.OK,
                        headers
                    )
                }
                "/copies/22/comparison" -> respond(
                    """{"target":{"id":22,"ownerId":2,"ownerName":"Sofia","gameId":2,"title":"Elden Ring","console":"PS5"},"theirCopies":[{"id":22,"ownerId":2,"ownerName":"Sofia","gameId":2,"title":"Elden Ring","console":"PS5"},{"id":23,"ownerId":2,"ownerName":"Sofia","gameId":3,"title":"Hades","console":"PS5"}],"ownWishlist":["Elden Ring"],"theirWishlist":["God of War"],"compatibility":100}""",
                    HttpStatusCode.OK,
                    headers
                )
                else -> error(request.url.encodedPath)
            }
        }
        createHttpClient(ApiEndpoint("https://unit.test/"), session, handler).use { client ->
            val repo = RestExchanges(client)
            val matched = repo.matches()
            assertEquals("Total", matched.single().matchType)
            val comparison = repo.comparison(22)
            assertEquals(listOf(22L, 23L), comparison.theirCopies.map { it.id })
        }
    }
}

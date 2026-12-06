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

    @Test fun expiredSessionIsClearedOnProtectedRequest() = runTest {
        val session = Session(Storage()).apply { save("expired") }
        val handler = MockEngine { respond("", HttpStatusCode.Unauthorized, headers) }
        createHttpClient(ApiEndpoint("https://unit.test/"), session, handler).use { client ->
            val failure = assertFailsWith<ApiFailure> { RestExchanges(client).exchanges("active") }
            assertEquals(Failure.Unauthorized, failure.reason)
            assertNull(session.token.value)
        }
    }
}

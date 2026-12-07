package ucb.playswap

import io.ktor.client.engine.mock.*
import io.ktor.http.*
import io.ktor.http.content.*
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import kotlin.test.*
import ucb.playswap.core.network.*
import ucb.playswap.feature.auth.data.repository.AuthRepositoryImpl
import ucb.playswap.feature.auth.domain.model.GeoLocation
import ucb.playswap.feature.auth.domain.model.RegisterData

class RegistrationApiTest {

    private class Storage : SessionStorage {

        private var value: String? = null

        override suspend fun read(): String? = value

        override suspend fun write(token: String?) {
            value = token
        }
    }

    private val headers = headersOf(
        HttpHeaders.ContentType,
        ContentType.Application.Json.toString()
    )

    private fun validRegistration() = RegisterData(
        username = "marcelo_test",
        name = "Marcelo",
        lastname = "Tester",
        email = "marcelo@example.test",
        password = "PlaySwapTest1234",
        biography = "I like video games.",
        location = GeoLocation(
            latitude = -17.3895,
            longitude = -66.1568
        ),
        consoleIds = listOf(1L, 5L)
    )

    // =========================================
    // REGISTRATION WITH LOCATION
    // =========================================

    @Test
    fun registrationSendsProfileAndCoordinates() = runTest {

        val session = Session(Storage())

        val handler = MockEngine { request ->

            assertEquals(
                HttpMethod.Post,
                request.method
            )

            assertEquals(
                "/auth/register",
                request.url.encodedPath
            )

            assertNull(
                request.headers[HttpHeaders.Authorization]
            )

            val body = Json.parseToJsonElement(
                (request.body as TextContent).text
            ).jsonObject

            assertEquals(
                "marcelo_test",
                body["username"]!!.jsonPrimitive.content
            )

            assertEquals(
                "Marcelo",
                body["name"]!!.jsonPrimitive.content
            )

            assertEquals(
                "Tester",
                body["lastname"]!!.jsonPrimitive.content
            )

            assertEquals(
                "marcelo@example.test",
                body["email"]!!.jsonPrimitive.content
            )

            assertEquals(
                "PlaySwapTest1234",
                body["password"]!!.jsonPrimitive.content
            )

            assertEquals(
                "I like video games.",
                body["biography"]!!.jsonPrimitive.content
            )

            assertEquals(
                -17.3895,
                body["latitude"]!!.jsonPrimitive.double
            )

            assertEquals(
                -66.1568,
                body["longitude"]!!.jsonPrimitive.double
            )

            assertEquals(
                listOf(1L, 5L),
                body["consoleIds"]!!
                    .jsonArray
                    .map {
                        it.jsonPrimitive.long
                    }
            )

            respond(
                """{"userId":42}""",
                HttpStatusCode.Created,
                headers
            )
        }

        createHttpClient(
            ApiEndpoint("https://unit.test/"),
            session,
            handler
        ).use { client ->

            val repository =
                AuthRepositoryImpl(client, session)

            val id = repository.register(
                validRegistration()
            )

            assertEquals(42L, id)

            // Registration must not create
            // an authenticated session.

            assertNull(session.token.value)
        }
    }

    // =========================================
    // REGISTRATION WITHOUT LOCATION
    // =========================================

    @Test
    fun registrationWithoutLocationSendsNullCoordinates() =
        runTest {

            val session = Session(Storage())

            val handler = MockEngine { request ->

                val body = Json.parseToJsonElement(
                    (request.body as TextContent).text
                ).jsonObject

                assertEquals(
                    JsonNull,
                    body["latitude"]
                )

                assertEquals(
                    JsonNull,
                    body["longitude"]
                )

                respond(
                    """{"userId":43}""",
                    HttpStatusCode.Created,
                    headers
                )
            }

            createHttpClient(
                ApiEndpoint("https://unit.test/"),
                session,
                handler
            ).use { client ->

                val repository =
                    AuthRepositoryImpl(client, session)

                val id = repository.register(
                    validRegistration().copy(
                        location = null
                    )
                )

                assertEquals(43L, id)
            }
        }

    // =========================================
    // DUPLICATE CONSOLES
    // =========================================

    @Test
    fun registrationRemovesDuplicateConsoleIds() = runTest {

        val session = Session(Storage())

        val handler = MockEngine { request ->

            val body = Json.parseToJsonElement(
                (request.body as TextContent).text
            ).jsonObject

            val consoleIds = body["consoleIds"]!!
                .jsonArray
                .map {
                    it.jsonPrimitive.long
                }

            assertEquals(
                listOf(5L, 1L),
                consoleIds
            )

            respond(
                """{"userId":44}""",
                HttpStatusCode.Created,
                headers
            )
        }

        createHttpClient(
            ApiEndpoint("https://unit.test/"),
            session,
            handler
        ).use { client ->

            val repository =
                AuthRepositoryImpl(client, session)

            repository.register(
                validRegistration().copy(
                    consoleIds =
                        listOf(5L, 1L, 5L, 1L)
                )
            )
        }
    }

    // =========================================
    // PUBLIC CONSOLE CATALOG
    // =========================================

    @Test
    fun registrationLoadsPublicConsoleCatalog() = runTest {

        val session = Session(Storage())

        val handler = MockEngine { request ->

            assertEquals(
                HttpMethod.Get,
                request.method
            )

            assertEquals(
                "/auth/consoles",
                request.url.encodedPath
            )

            assertNull(
                request.headers[HttpHeaders.Authorization]
            )

            respond(
                """
                [
                    {
                        "id": 1,
                        "name": "PlayStation 5",
                        "manufacturer": "Sony",
                        "picture": "playstation-5"
                    },
                    {
                        "id": 5,
                        "name": "Nintendo Switch",
                        "manufacturer": "Nintendo",
                        "picture": "nintendo-switch"
                    }
                ]
                """.trimIndent(),
                HttpStatusCode.OK,
                headers
            )
        }

        createHttpClient(
            ApiEndpoint("https://unit.test/"),
            session,
            handler
        ).use { client ->

            val repository =
                AuthRepositoryImpl(client, session)

            val consoles =
                repository.getRegistrationConsoles()

            assertEquals(2, consoles.size)

            assertEquals(
                1L,
                consoles[0].id
            )

            assertEquals(
                "PlayStation 5",
                consoles[0].name
            )

            assertEquals(
                5L,
                consoles[1].id
            )

            assertEquals(
                "Nintendo",
                consoles[1].manufacturer
            )
        }
    }

    // =========================================
    // DUPLICATE ACCOUNT
    // =========================================

    @Test
    fun duplicateAccountProducesConflictFailure() = runTest {

        val session = Session(Storage())

        val handler = MockEngine {

            respond(
                """{"title":"Email or username already registered."}""",
                HttpStatusCode.Conflict,
                headers
            )
        }

        createHttpClient(
            ApiEndpoint("https://unit.test/"),
            session,
            handler
        ).use { client ->

            val repository =
                AuthRepositoryImpl(client, session)

            val failure =
                assertFailsWith<ApiFailure> {

                    repository.register(
                        validRegistration()
                    )
                }

            assertEquals(
                Failure.Conflict,
                failure.reason
            )

            assertNull(session.token.value)
        }
    }

    // =========================================
    // INVALID REGISTRATION
    // =========================================

    @Test
    fun badRequestProducesValidationFailure() = runTest {

        val session = Session(Storage())

        val handler = MockEngine {

            respond(
                """{"title":"Invalid geographic coordinates."}""",
                HttpStatusCode.BadRequest,
                headers
            )
        }

        createHttpClient(
            ApiEndpoint("https://unit.test/"),
            session,
            handler
        ).use { client ->

            val repository =
                AuthRepositoryImpl(client, session)

            val failure =
                assertFailsWith<ApiFailure> {

                    repository.register(
                        validRegistration().copy(
                            location = GeoLocation(
                                95.0,
                                -66.0
                            )
                        )
                    )
                }

            assertEquals(
                Failure.Validation,
                failure.reason
            )
        }
    }

    // =========================================
    // SERVER ERROR
    // =========================================

    @Test
    fun serverErrorProducesServerFailure() = runTest {

        val session = Session(Storage())

        val handler = MockEngine {

            respond(
                """{"title":"Internal Server Error"}""",
                HttpStatusCode.InternalServerError,
                headers
            )
        }

        createHttpClient(
            ApiEndpoint("https://unit.test/"),
            session,
            handler
        ).use { client ->

            val repository =
                AuthRepositoryImpl(client, session)

            val failure =
                assertFailsWith<ApiFailure> {

                    repository.register(
                        validRegistration()
                    )
                }

            assertEquals(
                Failure.Server,
                failure.reason
            )
        }
    }
}
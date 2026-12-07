package ucb.playswap.core.network

import io.ktor.client.*
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.*
import io.ktor.client.plugins.api.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

fun createHttpClient(endpoint: ApiEndpoint, session: Session, engine: HttpClientEngine? = null): HttpClient {
    val configure: HttpClientConfig<*>.() -> Unit = {
        followRedirects = false
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        install(HttpTimeout) { requestTimeoutMillis = 15_000 }
        defaultRequest {
            url(endpoint.url)
            contentType(ContentType.Application.Json)
        }
        install(createClientPlugin("SessionToken") {
            onRequest { request, _ ->
                if (endpoint.url.isBlank()) throw ApiFailure(Failure.Network)
                if (request.headers[HttpHeaders.Authorization] == null && !request.url.encodedPath.endsWith("/auth/login")) session.token.value?.let { request.bearerAuth(it) }
            }
        })
        HttpResponseValidator {
            validateResponse { response ->
                if (!response.status.isSuccess()) {
                    val reason = when (response.status.value) {
                        400 -> Failure.Validation
                        401 -> Failure.Unauthorized
                        403 -> Failure.Forbidden
                        404 -> Failure.Missing
                        409 -> Failure.Conflict
                        429 -> Failure.RateLimited
                        else -> Failure.Server
                    }
                    if (reason == Failure.Unauthorized) response.call.request.headers[HttpHeaders.Authorization]
                        ?.removePrefix("Bearer ")?.let { session.invalidate(it) }
                    throw ApiFailure(reason)
                }
            }
        }
    }
    return if (engine == null) HttpClient(configure) else HttpClient(engine, configure)
}

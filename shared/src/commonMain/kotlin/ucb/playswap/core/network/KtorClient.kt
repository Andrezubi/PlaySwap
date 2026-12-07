package ucb.playswap.core.network

import io.ktor.client.*
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.*
import io.ktor.client.plugins.api.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

fun createHttpClient(endpoint: ApiEndpoint, session: Session, engine: HttpClientEngine? = null): HttpClient {
    val configure: HttpClientConfig<*>.() -> Unit = {
        followRedirects = false
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        install(HttpTimeout) { requestTimeoutMillis = 15_000 }
        defaultRequest {
            url(endpoint.url)
            contentType(ContentType.Application.Json)
            if (endpoint.url.contains("ngrok", ignoreCase = true)) {
                header("ngrok-skip-browser-warning", "true")
            }
        }
        install(createClientPlugin("SessionToken") {
            onRequest { request, _ ->
                if (endpoint.url.isBlank()) throw ApiFailure(Failure.Network)
                if (!request.url.encodedPath.endsWith("/auth/login")) session.token.value?.let { request.bearerAuth(it) }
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
    val client = if (engine == null) HttpClient(configure) else HttpClient(engine, configure)

    val fallback = endpoint.fallbackUrl?.trim()?.takeIf { it.isNotEmpty() && it != endpoint.url }
    if (fallback != null) {
        val fallbackParsed = Url(fallback)
        val primaryHost = runCatching { Url(endpoint.url).host }.getOrNull()
        client.plugin(HttpSend).intercept { request ->
            val isPrimary = primaryHost != null && request.url.host.equals(primaryHost, ignoreCase = true)
            if (!isPrimary) {
                return@intercept execute(request)
            }
            try {
                val call = execute(request)
                val status = call.response.status.value
                val ngrokOffline = call.response.headers.contains("ngrok-error-code") ||
                    status == 502 || status == 503 || status == 504
                if (!ngrokOffline) {
                    return@intercept call
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Primary unreachable (network/timeout/DNS); fall through to local backup
            }

            request.url {
                protocol = fallbackParsed.protocol
                host = fallbackParsed.host
                port = fallbackParsed.port
            }
            execute(request)
        }
    }

    return client
}

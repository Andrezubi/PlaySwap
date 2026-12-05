package ucb.playswap.core.network

enum class Failure { Validation, Unauthorized, Forbidden, Missing, Conflict, RateLimited, Network, Server }
class ApiFailure(val reason: Failure) : Exception()

suspend fun <T> apiCall(block: suspend () -> T): T = try {
    block()
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: ApiFailure) {
    throw e
} catch (e: io.ktor.utils.io.errors.IOException) {
    throw ApiFailure(Failure.Network)
} catch (e: kotlinx.serialization.SerializationException) {
    throw ApiFailure(Failure.Server)
}

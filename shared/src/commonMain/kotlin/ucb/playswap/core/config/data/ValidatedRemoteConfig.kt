package ucb.playswap.core.config.data

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.*
import ucb.playswap.core.config.*
import ucb.playswap.feature.exchange.domain.model.MAX_EXCHANGE_DAYS

/** The source returns only activated remote values. Missing keys use the compiled defaults. */
class ValidatedRemoteConfig(private val fetchValues: suspend () -> Map<String, String>) : RemoteConfigRepository {
    override suspend fun fetch(): AppParameters {
        val values = try {
            fetchValues()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return CompiledConfig.defaults
        }
        val defaults = CompiledConfig.defaults
        val durations = numbers(values["exchange_duration_options_days"]) { it.toIntOrNull()?.takeIf { n -> n in 1..365 } }
            ?.filter { it <= MAX_EXCHANGE_DAYS }?.takeIf { it.isNotEmpty() } ?: defaults.durationOptions
        val distances = numbers(values["search_distance_options_km"]) { it.toDoubleOrNull()?.takeIf { n -> n in 0.5..100.0 } }
            ?.takeIf { it == it.sorted() } ?: defaults.distanceOptions
        val preferredDays = (values["exchange_duration_default_days"] ?: defaults.defaultDuration.toString()).toIntOrNull()
        val preferredDistance = (values["search_distance_default_km"] ?: defaults.defaultDistance.toString()).toDoubleOrNull()
        val custom = values["exchange_max_custom_duration_days"]?.toIntOrNull()?.takeIf { it in 1..365 }
        return AppParameters(
            durationOptions = durations,
            defaultDuration = preferredDays?.takeIf { it in durations } ?: durations.first(),
            maxCustomDuration = minOf(custom ?: defaults.maxCustomDuration, MAX_EXCHANGE_DAYS),
            distanceOptions = distances,
            defaultDistance = preferredDistance?.takeIf { it in distances } ?: distances.first(),
            chatPollSeconds = values["chat_poll_interval_seconds"]?.toIntOrNull()?.takeIf { it in 3..60 } ?: defaults.chatPollSeconds
        )
    }

    private fun <T> numbers(raw: String?, parse: (String) -> T?): List<T>? {
        if (raw == null) return null
        val array = try {
            Json.parseToJsonElement(raw) as? JsonArray
        } catch (_: SerializationException) {
            null
        } ?: return null
        if (array.size !in 1..5) return null
        return array.map {
            val number = it as? JsonPrimitive ?: return null
            if (number.isString) return null
            parse(number.content) ?: return null
        }.distinct()
    }
}

package ucb.playswap

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import ucb.playswap.core.config.CompiledConfig
import ucb.playswap.core.config.data.ValidatedRemoteConfig
import kotlin.test.*

class RemoteConfigTest {
    @Test fun emptyAndUnavailableUseCompiledDefaults() = runTest {
        assertEquals(CompiledConfig.defaults, ValidatedRemoteConfig { emptyMap() }.fetch())
        assertEquals(CompiledConfig.defaults, ValidatedRemoteConfig { error("Offline") }.fetch())
        assertFailsWith<CancellationException> { ValidatedRemoteConfig { throw CancellationException() }.fetch() }
    }

    @Test fun validRemoteValuesAreTypedAndBoundedByBackend() = runTest {
        val config = ValidatedRemoteConfig { mapOf(
            "exchange_duration_options_days" to "[3,21,365]", "exchange_duration_default_days" to "365",
            "exchange_max_custom_duration_days" to "200", "search_distance_options_km" to "[0.5,3]",
            "search_distance_default_km" to "3", "chat_poll_interval_seconds" to "60"
        ) }.fetch()
        assertEquals(listOf(3, 21), config.durationOptions)
        assertEquals(3, config.defaultDuration)
        assertEquals(90, config.maxCustomDuration)
        assertEquals(listOf(0.5, 3.0), config.distanceOptions)
        assertEquals(3.0, config.defaultDistance)
        assertEquals(60, config.chatPollSeconds)
    }

    @Test fun malformedListsAndOutOfRangeScalarsFallBackIndependently() = runTest {
        for (invalid in listOf("{", "{}", "[]", "[1,2,3,4,5,6]", "[2.5]", "[0]", "[91,120]", """["7"]""")) {
            val config = ValidatedRemoteConfig { mapOf(
                "exchange_duration_options_days" to invalid, "exchange_max_custom_duration_days" to "-1",
                "search_distance_options_km" to "[10,1]", "chat_poll_interval_seconds" to "2"
            ) }.fetch()
            assertEquals(CompiledConfig.defaults, config, invalid)
        }
        val config = ValidatedRemoteConfig { mapOf("exchange_duration_options_days" to "[10,21,21]",
            "exchange_duration_default_days" to "21", "exchange_max_custom_duration_days" to "8",
            "search_distance_options_km" to "[2,3]", "search_distance_default_km" to "42") }.fetch()
        assertEquals(listOf(10, 21), config.durationOptions)
        assertEquals(21, config.defaultDuration)
        assertEquals(8, config.maxCustomDuration)
        assertEquals(2.0, config.defaultDistance)
    }
}

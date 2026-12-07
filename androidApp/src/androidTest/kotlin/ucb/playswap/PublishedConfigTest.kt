package ucb.playswap

import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.tasks.Tasks
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class PublishedConfigTest {
    @Test fun fetchesChangedDurationFromPublishedTemplate() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("publishedConfig") == "true")
        val config = FirebaseRemoteConfig.getInstance()
        Tasks.await(config.setConfigSettingsAsync(FirebaseRemoteConfigSettings.Builder()
            .setMinimumFetchIntervalInSeconds(0).setFetchTimeoutInSeconds(10).build()), 15, TimeUnit.SECONDS)
        Tasks.await(config.fetchAndActivate(), 20, TimeUnit.SECONDS)
        val options = config.getValue("exchange_duration_options_days")
        val selected = config.getValue("exchange_duration_default_days")
        assertEquals("Duration options must come from the published template", FirebaseRemoteConfig.VALUE_SOURCE_REMOTE, options.source)
        assertEquals("Default must come from the published template", FirebaseRemoteConfig.VALUE_SOURCE_REMOTE, selected.source)
        val days = JSONArray(options.asString())
        val received = (0 until days.length()).map(days::getInt)
        assertTrue("The template should demonstrate a change from the compiled options", received != listOf(7, 14, 30))
        assertTrue("Published default must appear among the options", selected.asLong().toInt() in received)
        android.util.Log.i("PlaySwapDemo", "Remote options=$received, selected=${selected.asLong()}")
    }
}

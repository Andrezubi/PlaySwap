package ucb.playswap.core.config

import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.tasks.await

internal suspend fun fetchFirebaseParameters(debuggable: Boolean): Map<String, String> {
    val config = FirebaseRemoteConfig.getInstance()
    val settings = FirebaseRemoteConfigSettings.Builder().setFetchTimeoutInSeconds(5)
    if (debuggable) settings.setMinimumFetchIntervalInSeconds(0)
    config.setConfigSettingsAsync(settings.build()).await()
    config.fetchAndActivate().await()
    return config.all.filterValues { it.source == FirebaseRemoteConfig.VALUE_SOURCE_REMOTE }
        .mapValues { it.value.asString() }
}

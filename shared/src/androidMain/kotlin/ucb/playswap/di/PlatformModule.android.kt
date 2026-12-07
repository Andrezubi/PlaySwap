package ucb.playswap.di

import org.koin.core.module.Module
import org.koin.dsl.module
import ucb.playswap.core.network.*
import ucb.playswap.core.config.*
import ucb.playswap.core.config.data.ValidatedRemoteConfig
import android.content.pm.ApplicationInfo
import android.content.Context
import android.content.pm.PackageManager

import ucb.playswap.feature.profile.data.StoredPreferences
import ucb.playswap.feature.profile.domain.PreferencesRepository

actual fun platformModule(): Module = module {
    single<PreferencesRepository> {
        StoredPreferences(get<Context>().filesDir.resolve("app.preferences_pb").absolutePath)
    }
    single<RemoteConfigRepository> {
        val debug = get<Context>().applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        ValidatedRemoteConfig { fetchFirebaseParameters(debug) }
    }
    single<SessionStorage> { AndroidSessionStorage(get()) }
    single {
        val ctx = get<Context>()
        val info = ctx.packageManager.getApplicationInfo(ctx.packageName, PackageManager.GET_META_DATA)
        val primary = info.metaData?.getString("ucb.playswap.API_URL").orEmpty()
        val fallback = info.metaData?.getString("ucb.playswap.FALLBACK_API_URL")?.takeIf { it.isNotBlank() }
        ApiEndpoint(primary, fallback)
    }
}

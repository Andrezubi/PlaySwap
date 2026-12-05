package ucb.playswap.di

import org.koin.core.module.Module
import org.koin.dsl.module
import ucb.playswap.core.network.*
import android.content.Context
import android.content.pm.PackageManager

actual fun platformModule(): Module = module {
    single<SessionStorage> { AndroidSessionStorage(get()) }
    single {
        val ctx = get<Context>()
        val info = ctx.packageManager.getApplicationInfo(ctx.packageName, PackageManager.GET_META_DATA)
        ApiEndpoint(info.metaData?.getString("ucb.playswap.API_URL").orEmpty())
    }
}

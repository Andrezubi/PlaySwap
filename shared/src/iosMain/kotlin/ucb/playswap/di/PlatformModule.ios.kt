package ucb.playswap.di

import org.koin.core.module.Module
import org.koin.dsl.module
import ucb.playswap.core.network.*
import platform.Foundation.NSBundle

actual fun platformModule(): Module = module {
    single<SessionStorage> { object : SessionStorage {
        private var token: String? = null
        override suspend fun read() = token
        override suspend fun write(token: String?) { this.token = token }
    } }
    single { ApiEndpoint(NSBundle.mainBundle.objectForInfoDictionaryKey("PlaySwapApiUrl") as? String ?: "") }
}

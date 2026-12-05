package ucb.playswap.di

import org.koin.dsl.module
import ucb.playswap.feature.auth.data.repository.AuthRepositoryImpl
import ucb.playswap.feature.auth.domain.repository.AuthRepository

val dataModule = module {
    single<AuthRepository> { AuthRepositoryImpl(get(), get()) }
    single<ucb.playswap.feature.exchange.domain.repository.ExchangeRepository> {
        ucb.playswap.feature.exchange.data.repository.RestExchanges(get())
    }
}

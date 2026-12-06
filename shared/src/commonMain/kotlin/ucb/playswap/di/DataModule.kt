package ucb.playswap.di

import org.koin.dsl.module
import ucb.playswap.feature.auth.data.repository.AuthRepositoryImpl
import ucb.playswap.feature.auth.domain.repository.AuthRepository
import ucb.playswap.feature.notification.data.RestNotifications
import ucb.playswap.feature.notification.domain.NotificationRepository

val dataModule = module {
    single<NotificationRepository> { RestNotifications(get()) }
    single<AuthRepository> { AuthRepositoryImpl(get(), get()) }
    single<ucb.playswap.feature.exchange.domain.repository.ExchangeRepository> {
        ucb.playswap.feature.exchange.data.repository.RestExchanges(get())
    }
}

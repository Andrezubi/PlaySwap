package ucb.playswap.di

import org.koin.dsl.module
import ucb.playswap.feature.auth.data.repository.AuthRepositoryImpl
import ucb.playswap.feature.auth.domain.repository.AuthRepository
import ucb.playswap.feature.notification.data.RestNotifications
import ucb.playswap.feature.notification.domain.NotificationRepository

import ucb.playswap.feature.profile.domain.ProfileRepository
import ucb.playswap.feature.profile.data.RestProfile

val dataModule = module {
    single<ucb.playswap.feature.chat.domain.repository.ChatRepository> {
        ucb.playswap.feature.chat.data.repository.RestChat(get())
    }
    single<ProfileRepository> { RestProfile(get()) }
    single<NotificationRepository> { RestNotifications(get()) }
    single<AuthRepository> { AuthRepositoryImpl(get(), get()) }
    single<ucb.playswap.feature.exchange.domain.repository.ExchangeRepository> {
        ucb.playswap.feature.exchange.data.repository.RestExchanges(get())
    }
    single<ucb.playswap.feature.game.domain.repository.GameLibraryRepository> {
        ucb.playswap.feature.game.data.repository.RestGameLibrary(get())
    }
    single<ucb.playswap.feature.game.domain.repository.GameImageRepository> {
        ucb.playswap.feature.game.data.repository.LocalGameImageRepository()
    }
}

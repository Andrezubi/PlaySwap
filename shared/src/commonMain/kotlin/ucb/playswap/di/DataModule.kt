package ucb.playswap.di

import org.koin.dsl.module
import ucb.playswap.feature.auth.data.datasource.AuthRemoteDataSource
import ucb.playswap.feature.auth.data.repository.AuthRepositoryImpl
import ucb.playswap.feature.auth.data.service.AuthService
import ucb.playswap.feature.auth.domain.repository.AuthRepository
import ucb.playswap.feature.chat.data.datasource.ChatRemoteDataSource
import ucb.playswap.feature.chat.data.repository.RestChat
import ucb.playswap.feature.chat.data.service.ChatService
import ucb.playswap.feature.chat.domain.repository.ChatRepository
import ucb.playswap.feature.exchange.data.datasource.ExchangeRemoteDataSource
import ucb.playswap.feature.exchange.data.repository.RestExchanges
import ucb.playswap.feature.exchange.data.service.ExchangeService
import ucb.playswap.feature.exchange.domain.repository.ExchangeRepository
import ucb.playswap.feature.game.data.datasource.GameLibraryRemoteDataSource
import ucb.playswap.feature.game.data.repository.LocalGameImageRepository
import ucb.playswap.feature.game.data.repository.RestGameLibrary
import ucb.playswap.feature.game.data.service.GameLibraryService
import ucb.playswap.feature.game.domain.repository.GameImageRepository
import ucb.playswap.feature.game.domain.repository.GameLibraryRepository
import ucb.playswap.feature.notification.data.RestNotifications
import ucb.playswap.feature.notification.data.datasource.NotificationRemoteDataSource
import ucb.playswap.feature.notification.data.service.NotificationService
import ucb.playswap.feature.notification.domain.NotificationRepository
import ucb.playswap.feature.profile.data.RestProfile
import ucb.playswap.feature.profile.data.datasource.ProfileRemoteDataSource
import ucb.playswap.feature.profile.data.service.ProfileService
import ucb.playswap.feature.profile.domain.ProfileRepository

val dataModule = module {
    single<AuthRemoteDataSource> { AuthService(get()) }
    single<AuthRepository> { AuthRepositoryImpl(get<AuthRemoteDataSource>(), get()) }

    single<ChatRemoteDataSource> { ChatService(get()) }
    single<ChatRepository> { RestChat(get<ChatRemoteDataSource>()) }

    single<ExchangeRemoteDataSource> { ExchangeService(get()) }
    single<ExchangeRepository> { RestExchanges(get<ExchangeRemoteDataSource>()) }

    single<GameLibraryRemoteDataSource> { GameLibraryService(get()) }
    single<GameLibraryRepository> { RestGameLibrary(get<GameLibraryRemoteDataSource>()) }
    single<GameImageRepository> { LocalGameImageRepository() }

    single<NotificationRemoteDataSource> { NotificationService(get()) }
    single<NotificationRepository> { RestNotifications(get<NotificationRemoteDataSource>()) }

    single<ProfileRemoteDataSource> { ProfileService(get()) }
    single<ProfileRepository> { RestProfile(get<ProfileRemoteDataSource>()) }
}

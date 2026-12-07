package ucb.playswap.di

import ucb.playswap.feature.chat.presentation.viewmodel.ChatViewModel
import ucb.playswap.feature.chat.presentation.viewmodel.ConversationsViewModel
import org.koin.core.module.dsl.viewModelOf
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeViewModel
import org.koin.dsl.module
import ucb.playswap.feature.auth.presentation.viewmodel.AuthViewModel
import ucb.playswap.feature.notification.presentation.NotificationViewModel

import ucb.playswap.feature.profile.presentation.viewmodel.PreferencesViewModel
import ucb.playswap.feature.profile.presentation.viewmodel.ProfileViewModel
import ucb.playswap.feature.game.presentation.viewmodel.MyGamesViewModel
import ucb.playswap.feature.game.presentation.viewmodel.AddGameViewModel

val presentationModule = module {
    viewModelOf(::ChatViewModel)
    viewModelOf(::ConversationsViewModel)
    viewModelOf(::PreferencesViewModel)
    viewModelOf(::ProfileViewModel)
    viewModelOf(::AuthViewModel)
    viewModelOf(::ExchangeViewModel)
    viewModelOf(::NotificationViewModel)
    viewModelOf(::MyGamesViewModel)
    viewModelOf(::AddGameViewModel)
}

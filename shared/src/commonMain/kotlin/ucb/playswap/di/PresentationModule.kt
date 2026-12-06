package ucb.playswap.di

import org.koin.core.module.dsl.viewModelOf
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeViewModel
import org.koin.dsl.module
import ucb.playswap.feature.auth.presentation.viewmodel.AuthViewModel
import ucb.playswap.feature.notification.presentation.NotificationViewModel

val presentationModule = module {
    viewModelOf(::AuthViewModel)
    viewModelOf(::ExchangeViewModel)
    viewModelOf(::NotificationViewModel)
}

package ucb.playswap.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import ucb.playswap.core.config.domain.usecase.GetAppParametersUseCase
import ucb.playswap.feature.auth.domain.usecase.GetRegistrationConsolesUseCase
import ucb.playswap.feature.auth.domain.usecase.LoginUseCase
import ucb.playswap.feature.auth.domain.usecase.RegisterUseCase
import ucb.playswap.feature.auth.presentation.viewmodel.AppSessionViewModel
import ucb.playswap.feature.auth.presentation.viewmodel.AuthViewModel
import ucb.playswap.feature.auth.presentation.viewmodel.ConsoleSelectionViewModel
import ucb.playswap.feature.auth.presentation.viewmodel.ProfileCreationViewModel
import ucb.playswap.feature.auth.presentation.viewmodel.SplashViewModel
import ucb.playswap.feature.auth.presentation.viewmodel.WelcomeViewModel
import ucb.playswap.feature.chat.domain.usecase.GetConversationUseCase
import ucb.playswap.feature.chat.domain.usecase.GetConversationsPageUseCase
import ucb.playswap.feature.chat.domain.usecase.GetMessagesPageUseCase
import ucb.playswap.feature.chat.domain.usecase.GetOrCreateDirectConversationUseCase
import ucb.playswap.feature.chat.domain.usecase.MarkConversationReadUseCase
import ucb.playswap.feature.chat.domain.usecase.SendMessageUseCase
import ucb.playswap.feature.chat.presentation.viewmodel.ChatViewModel
import ucb.playswap.feature.chat.presentation.viewmodel.ConversationsViewModel
import ucb.playswap.feature.exchange.domain.usecase.AcceptExchangeUseCase
import ucb.playswap.feature.exchange.domain.usecase.ConfirmExchangeReturnUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetCatalogCopiesUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetCurrentUserNameUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetExchangesUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetLibraryComparisonUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetMatchCopiesUseCase
import ucb.playswap.feature.exchange.domain.usecase.ProposeExchangeUseCase
import ucb.playswap.feature.exchange.domain.usecase.RejectExchangeUseCase
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeViewModel
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangesListViewModel
import ucb.playswap.feature.exchange.presentation.viewmodel.MatchDetailViewModel
import ucb.playswap.feature.exchange.presentation.viewmodel.RequestSentViewModel
import ucb.playswap.feature.game.domain.usecase.AddOwnedCopyUseCase
import ucb.playswap.feature.game.domain.usecase.AddToWishlistUseCase
import ucb.playswap.feature.game.domain.usecase.GetCatalogGamesUseCase
import ucb.playswap.feature.game.domain.usecase.GetConsolesUseCase
import ucb.playswap.feature.game.domain.usecase.GetOwnedCopiesUseCase
import ucb.playswap.feature.game.domain.usecase.GetWishlistUseCase
import ucb.playswap.feature.game.domain.usecase.RemoveFromWishlistUseCase
import ucb.playswap.feature.game.domain.usecase.RemoveOwnedCopyUseCase
import ucb.playswap.feature.game.presentation.viewmodel.AddGameViewModel
import ucb.playswap.feature.game.presentation.viewmodel.MyGamesViewModel
import ucb.playswap.feature.home.presentation.viewmodel.HomeViewModel
import ucb.playswap.feature.home.presentation.viewmodel.SearchViewModel
import ucb.playswap.feature.notification.domain.usecase.GetNotificationsPageUseCase
import ucb.playswap.feature.notification.domain.usecase.MarkNotificationReadUseCase
import ucb.playswap.feature.notification.presentation.viewmodel.NotificationViewModel
import ucb.playswap.feature.profile.domain.usecase.GetOwnProfileUseCase
import ucb.playswap.feature.profile.domain.usecase.ObservePreferencesUseCase
import ucb.playswap.feature.profile.domain.usecase.UpdateLanguageUseCase
import ucb.playswap.feature.profile.domain.usecase.UpdateNotificationsPreferenceUseCase
import ucb.playswap.feature.profile.domain.usecase.UpdateThemeUseCase
import ucb.playswap.feature.profile.presentation.viewmodel.PreferencesViewModel
import ucb.playswap.feature.profile.presentation.viewmodel.ProfileViewModel
import ucb.playswap.feature.profile.presentation.viewmodel.RatingViewModel

val presentationModule = module {
    viewModel { AppSessionViewModel(get(), get(), get()) }
    viewModel { SplashViewModel(get()) }
    viewModelOf(::WelcomeViewModel)
    viewModelOf(::ConsoleSelectionViewModel)
    viewModelOf(::ProfileCreationViewModel)
    viewModel { AuthViewModel(get<LoginUseCase>(), get<RegisterUseCase>(), get<GetRegistrationConsolesUseCase>()) }

    viewModel { HomeViewModel(get(), get(), get()) }
    viewModel { SearchViewModel(get(), get()) }

    viewModel {
        MyGamesViewModel(
            get<GetOwnedCopiesUseCase>(),
            get<GetWishlistUseCase>(),
            get<RemoveOwnedCopyUseCase>(),
            get<RemoveFromWishlistUseCase>()
        )
    }
    viewModel {
        AddGameViewModel(
            get<GetConsolesUseCase>(),
            get<GetCatalogGamesUseCase>(),
            get<GetWishlistUseCase>(),
            get<GetOwnedCopiesUseCase>(),
            get<AddToWishlistUseCase>(),
            get<AddOwnedCopyUseCase>()
        )
    }

    viewModel {
        ExchangeViewModel(
            get<GetCatalogCopiesUseCase>(),
            get<GetMatchCopiesUseCase>(),
            get<GetLibraryComparisonUseCase>(),
            get<GetCurrentUserNameUseCase>(),
            get<ProposeExchangeUseCase>(),
            get<GetExchangesUseCase>(),
            get<AcceptExchangeUseCase>(),
            get<RejectExchangeUseCase>(),
            get<ConfirmExchangeReturnUseCase>(),
            get<GetAppParametersUseCase>()
        )
    }
    viewModel { MatchDetailViewModel(get(), get()) }
    viewModelOf(::RequestSentViewModel)
    viewModel { ExchangesListViewModel(get(), get(), get(), get()) }

    viewModel {
        ChatViewModel(
            get<GetConversationsPageUseCase>(),
            get<GetConversationUseCase>(),
            get<GetOrCreateDirectConversationUseCase>(),
            get<GetMessagesPageUseCase>(),
            get<SendMessageUseCase>(),
            get<MarkConversationReadUseCase>(),
            get<GetAppParametersUseCase>()
        )
    }
    viewModel {
        ConversationsViewModel(
            get<GetConversationsPageUseCase>(),
            get<GetAppParametersUseCase>()
        )
    }

    viewModel {
        NotificationViewModel(
            get<GetNotificationsPageUseCase>(),
            get<MarkNotificationReadUseCase>()
        )
    }

    viewModel { ProfileViewModel(get<GetOwnProfileUseCase>()) }
    viewModel {
        PreferencesViewModel(
            get<ObservePreferencesUseCase>(),
            get<UpdateLanguageUseCase>(),
            get<UpdateThemeUseCase>(),
            get<UpdateNotificationsPreferenceUseCase>()
        )
    }
    viewModelOf(::RatingViewModel)
}

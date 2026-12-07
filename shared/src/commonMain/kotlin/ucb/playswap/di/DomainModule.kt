package ucb.playswap.di

import org.koin.dsl.module
import ucb.playswap.core.config.domain.usecase.GetAppParametersUseCase
import ucb.playswap.feature.auth.domain.usecase.GetRegistrationConsolesUseCase
import ucb.playswap.feature.auth.domain.usecase.LoginUseCase
import ucb.playswap.feature.auth.domain.usecase.LogoutUseCase
import ucb.playswap.feature.auth.domain.usecase.ObserveSessionTokenUseCase
import ucb.playswap.feature.auth.domain.usecase.RegisterUseCase
import ucb.playswap.feature.auth.domain.usecase.RestoreSessionUseCase
import ucb.playswap.feature.chat.domain.usecase.GetConversationUseCase
import ucb.playswap.feature.chat.domain.usecase.GetConversationsPageUseCase
import ucb.playswap.feature.chat.domain.usecase.GetMessagesPageUseCase
import ucb.playswap.feature.chat.domain.usecase.GetOrCreateDirectConversationUseCase
import ucb.playswap.feature.chat.domain.usecase.MarkConversationReadUseCase
import ucb.playswap.feature.chat.domain.usecase.SendMessageUseCase
import ucb.playswap.feature.exchange.domain.usecase.AcceptExchangeUseCase
import ucb.playswap.feature.exchange.domain.usecase.ConfirmExchangeReturnUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetCatalogCopiesUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetCurrentUserNameUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetExchangesUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetLibraryComparisonUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetMatchCopiesUseCase
import ucb.playswap.feature.exchange.domain.usecase.ProposeExchangeUseCase
import ucb.playswap.feature.exchange.domain.usecase.RejectExchangeUseCase
import ucb.playswap.feature.game.domain.usecase.AddOwnedCopyUseCase
import ucb.playswap.feature.game.domain.usecase.AddToWishlistUseCase
import ucb.playswap.feature.game.domain.usecase.GetCatalogGamesUseCase
import ucb.playswap.feature.game.domain.usecase.GetConsolesUseCase
import ucb.playswap.feature.game.domain.usecase.GetOwnedCopiesUseCase
import ucb.playswap.feature.game.domain.usecase.GetWishlistUseCase
import ucb.playswap.feature.game.domain.usecase.RemoveFromWishlistUseCase
import ucb.playswap.feature.game.domain.usecase.RemoveOwnedCopyUseCase
import ucb.playswap.feature.game.domain.usecase.ResolveGameCoverUseCase
import ucb.playswap.feature.notification.domain.usecase.GetNotificationsPageUseCase
import ucb.playswap.feature.notification.domain.usecase.GetUnreadNotificationsCountUseCase
import ucb.playswap.feature.notification.domain.usecase.MarkNotificationReadUseCase
import ucb.playswap.feature.profile.domain.usecase.GetOwnProfileUseCase
import ucb.playswap.feature.profile.domain.usecase.ObservePreferencesUseCase
import ucb.playswap.feature.profile.domain.usecase.UpdateLanguageUseCase
import ucb.playswap.feature.profile.domain.usecase.UpdateNotificationsPreferenceUseCase
import ucb.playswap.feature.profile.domain.usecase.UpdateThemeUseCase

val domainModule = module {
    factory { GetAppParametersUseCase(get()) }

    factory { LoginUseCase(get()) }
    factory { RegisterUseCase(get()) }
    factory { GetRegistrationConsolesUseCase(get()) }
    factory { ObserveSessionTokenUseCase(get()) }
    factory { RestoreSessionUseCase(get()) }
    factory { LogoutUseCase(get()) }

    factory { GetConversationsPageUseCase(get()) }
    factory { GetConversationUseCase(get()) }
    factory { GetOrCreateDirectConversationUseCase(get()) }
    factory { GetMessagesPageUseCase(get()) }
    factory { SendMessageUseCase(get()) }
    factory { MarkConversationReadUseCase(get()) }

    factory { GetCatalogCopiesUseCase(get()) }
    factory { GetMatchCopiesUseCase(get()) }
    factory { GetLibraryComparisonUseCase(get()) }
    factory { GetCurrentUserNameUseCase(get()) }
    factory { ProposeExchangeUseCase(get()) }
    factory { GetExchangesUseCase(get()) }
    factory { AcceptExchangeUseCase(get()) }
    factory { RejectExchangeUseCase(get()) }
    factory { ConfirmExchangeReturnUseCase(get()) }

    factory { GetConsolesUseCase(get()) }
    factory { GetCatalogGamesUseCase(get()) }
    factory { GetOwnedCopiesUseCase(get()) }
    factory { AddOwnedCopyUseCase(get()) }
    factory { RemoveOwnedCopyUseCase(get()) }
    factory { GetWishlistUseCase(get()) }
    factory { AddToWishlistUseCase(get()) }
    factory { RemoveFromWishlistUseCase(get()) }
    factory { ResolveGameCoverUseCase(get()) }

    factory { GetNotificationsPageUseCase(get()) }
    factory { GetUnreadNotificationsCountUseCase(get()) }
    factory { MarkNotificationReadUseCase(get()) }

    factory { GetOwnProfileUseCase(get()) }
    factory { ObservePreferencesUseCase(get()) }
    factory { UpdateLanguageUseCase(get()) }
    factory { UpdateThemeUseCase(get()) }
    factory { UpdateNotificationsPreferenceUseCase(get()) }
}

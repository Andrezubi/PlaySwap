package ucb.playswap.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.koin.compose.viewmodel.koinViewModel
import ucb.playswap.core.theme.PlaySwapTheme
import ucb.playswap.feature.auth.presentation.screen.LoginScreen
import ucb.playswap.feature.auth.presentation.screen.RegistrationConsoleSelectionScreen
import ucb.playswap.feature.auth.presentation.screen.RegistrationProfileScreen
import ucb.playswap.feature.auth.presentation.screen.SplashScreen
import ucb.playswap.feature.auth.presentation.screen.WelcomeScreen
import ucb.playswap.feature.auth.presentation.viewmodel.AppSessionEvent
import ucb.playswap.feature.auth.presentation.viewmodel.AppSessionViewModel
import ucb.playswap.feature.chat.presentation.screen.ChatScreen
import ucb.playswap.feature.exchange.presentation.screen.ExchangesListScreen
import ucb.playswap.feature.exchange.presentation.screen.RequestFormScreen
import ucb.playswap.feature.exchange.presentation.screen.RequestSentScreen
import ucb.playswap.feature.game.presentation.screen.AddGameScreen
import ucb.playswap.feature.game.presentation.screen.MatchDetailScreen
import ucb.playswap.feature.notification.presentation.screen.NotificationsScreen
import ucb.playswap.feature.profile.domain.AppTheme
import ucb.playswap.feature.profile.presentation.screen.ProfileScreen
import ucb.playswap.feature.profile.presentation.screen.RatingScreen
import ucb.playswap.feature.profile.presentation.screen.SettingsScreen
import ucb.playswap.feature.profile.presentation.viewmodel.PreferencesViewModel

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController()
) {
    val sessionVm = koinViewModel<AppSessionViewModel>()
    val sessionState by sessionVm.state.collectAsStateWithLifecycle()
    val preferencesVm = koinViewModel<PreferencesViewModel>()
    val saved by preferencesVm.preferences.collectAsStateWithLifecycle()
    val preferences = saved ?: return
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination

    LaunchedEffect(sessionVm) {
        sessionVm.onEvent(AppSessionEvent.OnRestore)
    }
    if (!sessionState.restored) return

    LaunchedEffect(sessionState.token, destination) {
        if (sessionState.token == null && destination != null && !destination.hasRoute<NavRoute.Splash>() &&
            !destination.hasRoute<NavRoute.Welcome>() && !destination.hasRoute<NavRoute.Login>() &&
            !destination.hasRoute<NavRoute.ConsoleSelection>() && !destination.hasRoute<NavRoute.ProfileCreation>()
        ) {
            navController.navigate(NavRoute.Login) { popUpTo(navController.graph.id) { inclusive = true } }
        }
    }

    PlaySwapTheme(
        language = preferences.language,
        dark = when (preferences.theme) {
            AppTheme.System -> isSystemInDarkTheme()
            AppTheme.Dark -> true
            AppTheme.Light -> false
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = NavRoute.Splash
        ) {
            composable<NavRoute.Splash> {
                SplashScreen(
                    onNavigateToWelcome = {
                        navController.navigate(NavRoute.Welcome) { popUpTo<NavRoute.Splash> { inclusive = true } }
                    },
                    onNavigateToHome = {
                        navController.navigate(NavRoute.HomeFeed) { popUpTo<NavRoute.Splash> { inclusive = true } }
                    }
                )
            }
            composable<NavRoute.Welcome> {
                WelcomeScreen(
                    onNavigateToLogin = { navController.navigate(NavRoute.Login) },
                    onNavigateToRegister = { navController.navigate(NavRoute.ConsoleSelection) }
                )
            }
            composable<NavRoute.Login> {
                LoginScreen(
                    onLoginSuccess = {
                        navController.navigate(NavRoute.HomeFeed) { popUpTo<NavRoute.Login> { inclusive = true } }
                    },
                    onNavigateToRegister = { navController.navigate(NavRoute.ConsoleSelection) }
                )
            }
            composable<NavRoute.ConsoleSelection> {
                RegistrationConsoleSelectionScreen(
                    onContinue = { consoleIds ->
                        navController.navigate(
                            NavRoute.ProfileCreation(consoleIds = consoleIds.joinToString(","))
                        ) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable<NavRoute.ProfileCreation> { backStackEntry ->
                val route = backStackEntry.toRoute<NavRoute.ProfileCreation>()
                val selectedConsoleIds = route.consoleIds
                    .split(",")
                    .mapNotNull { it.toLongOrNull() }
                    .filter { it in 1L..4294967295L }
                    .distinct()
                RegistrationProfileScreen(
                    consoleIds = selectedConsoleIds,
                    onProfileCreated = {
                        navController.navigate(NavRoute.Login) {
                            popUpTo(navController.graph.id) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable<NavRoute.Notifications> {
                NotificationsScreen(
                    onOpenConversation = { navController.navigate(NavRoute.Chat(conversationId = it)) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable<NavRoute.HomeFeed> { entry ->
                MainTabs(entry, navController)
            }
            composable<NavRoute.MatchDetail> { backStackEntry ->
                val route = backStackEntry.toRoute<NavRoute.MatchDetail>()
                MatchDetailScreen(
                    gameId = route.gameId,
                    onBack = { navController.popBackStack() },
                    onRequestSwap = { offeredId, requestedId ->
                        navController.navigate(NavRoute.RequestForm(route.gameId, offeredId, requestedId))
                    },
                    onNavigateChat = { peer -> navController.navigate(NavRoute.Chat(peerId = peer)) }
                )
            }
            composable<NavRoute.AddGame> { backStackEntry ->
                val route = backStackEntry.toRoute<NavRoute.AddGame>()
                AddGameScreen(
                    target = route.target,
                    onBack = { navController.popBackStack() },
                    onGameAdded = { navController.popBackStack() }
                )
            }
            composable<NavRoute.RequestForm> { backStackEntry ->
                val route = backStackEntry.toRoute<NavRoute.RequestForm>()
                RequestFormScreen(
                    gameId = route.gameId,
                    onBack = { navController.popBackStack() },
                    onSubmitRequest = { navController.navigate(NavRoute.RequestSent) },
                    initialOfferedId = route.offeredId,
                    initialRequestedId = route.requestedId
                )
            }
            composable<NavRoute.RequestSent> {
                RequestSentScreen(
                    onNavigateHome = { navController.openMainTab(0) }
                )
            }
            composable<NavRoute.RelatedExchanges> { entry ->
                ExchangesListScreen(
                    counterpartId = entry.toRoute<NavRoute.RelatedExchanges>().counterpartId,
                    onBack = { navController.popBackStack() },
                    onConversations = { navController.openMainTab(5) },
                    onExchangeChat = { navController.popBackStack() }
                )
            }
            // Resolve destinations saved by previous versions into their primary tab.
            composable<NavRoute.Search> { LaunchedEffect(Unit) { navController.openMainTab(1) } }
            composable<NavRoute.MyGames> { LaunchedEffect(Unit) { navController.openMainTab(2) } }
            composable<NavRoute.ExchangesList> { LaunchedEffect(Unit) { navController.openMainTab(3) } }
            composable<NavRoute.Conversations> { LaunchedEffect(Unit) { navController.openMainTab(5) } }
            composable<NavRoute.Chat> { backStackEntry ->
                val route = backStackEntry.toRoute<NavRoute.Chat>()
                ChatScreen(
                    onNavigateToChats = { navController.openMainTab(5) },
                    onRelatedExchanges = { navController.navigate(NavRoute.RelatedExchanges(it)) },
                    conversationId = route.conversationId,
                    peerId = route.peerId,
                    exchangeId = route.exchangeId,
                    onBack = { navController.popBackStack() },
                    onNavigateToHome = { navController.openMainTab(0) },
                    onNavigateToSearch = { navController.openMainTab(1) },
                    onNavigateToMyGames = { navController.openMainTab(2) },
                    onNavigateToExchanges = { navController.openMainTab(3) },
                    onNavigateToProfile = { navController.navigate(NavRoute.Profile) }
                )
            }
            composable<NavRoute.Profile> {
                ProfileScreen(
                    onNavigateToChats = { navController.openMainTab(5) },
                    onBack = { navController.popBackStack() },
                    onNavigateSettings = { navController.navigate(NavRoute.Settings) },
                    onNavigateMyGames = { navController.openMainTab(2) },
                    onNavigateToHome = { navController.openMainTab(0) },
                    onNavigateToSearch = { navController.openMainTab(1) },
                    onNavigateToExchanges = { navController.openMainTab(3) }
                )
            }
            composable<NavRoute.Rating> {
                RatingScreen(
                    onBack = { navController.popBackStack() },
                    onSubmitRating = { navController.popBackStack() }
                )
            }
            composable<NavRoute.Settings> {
                SettingsScreen(
                    onNavigateToChats = { navController.openMainTab(5) },
                    preferences = preferences,
                    preferencesVm = preferencesVm,
                    onBack = { navController.popBackStack() },
                    onLogout = { sessionVm.onEvent(AppSessionEvent.OnLogout) },
                    onNavigateToHome = { navController.openMainTab(0) },
                    onNavigateToSearch = { navController.openMainTab(1) },
                    onNavigateToMyGames = { navController.openMainTab(2) },
                    onNavigateToExchanges = { navController.openMainTab(3) },
                    onNavigateToProfile = { navController.navigate(NavRoute.Profile) }
                )
            }
        }
    }
}

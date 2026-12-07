package ucb.playswap.navigation

import androidx.compose.runtime.*
import androidx.compose.foundation.isSystemInDarkTheme
import org.koin.compose.viewmodel.koinViewModel
import ucb.playswap.feature.profile.presentation.viewmodel.PreferencesViewModel
import ucb.playswap.feature.profile.domain.AppTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavDestination.Companion.hasRoute
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import ucb.playswap.core.network.Session
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import ucb.playswap.core.theme.PlaySwapTheme
import ucb.playswap.feature.auth.presentation.screen.*
import ucb.playswap.feature.chat.presentation.screen.ChatScreen
import ucb.playswap.feature.exchange.presentation.screen.*
import ucb.playswap.feature.game.presentation.screen.*
import ucb.playswap.feature.home.presentation.screen.*
import ucb.playswap.feature.profile.presentation.screen.*

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController()
) {
    val session = koinInject<Session>()
    val preferencesVm = koinViewModel<PreferencesViewModel>()
    val saved by preferencesVm.preferences.collectAsStateWithLifecycle()
    val preferences = saved ?: return
    val token by session.token.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    var restored by remember(session) { mutableStateOf(false) }
    LaunchedEffect(session) {
        session.restore()
        restored = true
    }
    if (!restored) return
    LaunchedEffect(token, destination) {
        if (token == null && destination != null && !destination.hasRoute<NavRoute.Splash>() &&
            !destination.hasRoute<NavRoute.Welcome>() && !destination.hasRoute<NavRoute.Login>() &&
            !destination.hasRoute<NavRoute.ConsoleSelection>() && !destination.hasRoute<NavRoute.ProfileCreation>()) {
            navController.navigate(NavRoute.Login) { popUpTo(navController.graph.id) { inclusive = true } }
        }
    }
    PlaySwapTheme(language = preferences.language, dark = when (preferences.theme) {
        AppTheme.System -> isSystemInDarkTheme()
        AppTheme.Dark -> true
        AppTheme.Light -> false
    }) {
        NavHost(
            navController = navController,
            startDestination = NavRoute.Splash
        ) {
            composable<NavRoute.Splash> {
                SplashScreen(
                    onNavigateToWelcome = { scope.launch {
                        val route: NavRoute = if (session.token.value == null) NavRoute.Welcome else NavRoute.HomeFeed
                        navController.navigate(route) { popUpTo<NavRoute.Splash> { inclusive = true } }
                    } }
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
                    onLoginSuccess = { navController.navigate(NavRoute.HomeFeed) { popUpTo<NavRoute.Login> { inclusive = true } } },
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
                ucb.playswap.feature.notification.presentation.NotificationsScreen(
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
                    conversationId = route.conversationId, peerId = route.peerId, exchangeId = route.exchangeId,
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
                    preferences = preferences, preferencesVm = preferencesVm,
                    onBack = { navController.popBackStack() },
                    onLogout = { scope.launch { session.save(null) } },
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

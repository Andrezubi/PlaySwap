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
                ConsoleSelectionScreen(
                    onConsoleSelected = { navController.navigate(NavRoute.ProfileCreation) }
                )
            }
            composable<NavRoute.ProfileCreation> {
                ProfileCreationScreen(
                    onProfileCreated = { navController.navigate(NavRoute.Login) { popUpTo<NavRoute.Welcome> { inclusive = true } } }
                )
            }
            composable<NavRoute.Notifications> {
                ucb.playswap.feature.notification.presentation.NotificationsScreen(
                    onOpenConversation = { navController.navigate(NavRoute.Chat(conversationId = it)) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable<NavRoute.HomeFeed> {
                HomeFeedScreen(
                    onNavigateToChats = { navController.navigate(NavRoute.Conversations) { launchSingleTop = true } },
                    onNavigateToNotifications = { navController.navigate(NavRoute.Notifications) },
                    onNavigateToDetail = { gameId -> navController.navigate(NavRoute.MatchDetail(gameId)) },
                    onNavigateToSearch = { navController.navigate(NavRoute.Search) },
                    onNavigateToMyGames = { navController.navigate(NavRoute.MyGames) },
                    onNavigateToExchanges = { navController.navigate(NavRoute.ExchangesList) },
                    onNavigateToProfile = { navController.navigate(NavRoute.Profile) }
                )
            }
            composable<NavRoute.Search> {
                SearchScreen(
                    onNavigateToChats = { navController.navigate(NavRoute.Conversations) { launchSingleTop = true } },
                    onBack = { navController.popBackStack() },
                    onNavigateToDetail = { gameId -> navController.navigate(NavRoute.MatchDetail(gameId)) },
                    onNavigateToHome = { navController.navigate(NavRoute.HomeFeed) { popUpTo<NavRoute.HomeFeed> { inclusive = true } } },
                    onNavigateToMyGames = { navController.navigate(NavRoute.MyGames) },
                    onNavigateToExchanges = { navController.navigate(NavRoute.ExchangesList) },
                    onNavigateToProfile = { navController.navigate(NavRoute.Profile) }
                )
            }
            composable<NavRoute.MatchDetail> { backStackEntry ->
                val route = backStackEntry.toRoute<NavRoute.MatchDetail>()
                MatchDetailScreen(
                    gameId = route.gameId,
                    onBack = { navController.popBackStack() },
                    onRequestSwap = { navController.navigate(NavRoute.RequestForm(route.gameId)) },
                    onNavigateChat = { peer -> navController.navigate(NavRoute.Chat(peerId = peer)) }
                )
            }
            composable<NavRoute.MyGames> {
                MyGamesScreen(
                    onNavigateToChats = { navController.navigate(NavRoute.Conversations) { launchSingleTop = true } },
                    onBack = { navController.popBackStack() },
                    onAddNewGame = { target -> navController.navigate(NavRoute.AddGame(target)) },
                    onNavigateToHome = { navController.navigate(NavRoute.HomeFeed) { popUpTo<NavRoute.HomeFeed> { inclusive = true } } },
                    onNavigateToSearch = { navController.navigate(NavRoute.Search) },
                    onNavigateToExchanges = { navController.navigate(NavRoute.ExchangesList) },
                    onNavigateToProfile = { navController.navigate(NavRoute.Profile) }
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
                    onSubmitRequest = { navController.navigate(NavRoute.RequestSent) }
                )
            }
            composable<NavRoute.RequestSent> {
                RequestSentScreen(
                    onNavigateHome = { navController.navigate(NavRoute.HomeFeed) { popUpTo<NavRoute.HomeFeed> { inclusive = true } } }
                )
            }
            composable<NavRoute.ExchangesList> {
                ExchangesListScreen(
                    onNavigateToChats = { navController.navigate(NavRoute.Conversations) { launchSingleTop = true } },
                    onConversations = { navController.navigate(NavRoute.Conversations) },
                    onExchangeChat = { navController.navigate(NavRoute.Chat(exchangeId = it)) },
                    onBack = { navController.popBackStack() },
                    onNavigateToHome = { navController.navigate(NavRoute.HomeFeed) { popUpTo<NavRoute.HomeFeed> { inclusive = true } } },
                    onNavigateToSearch = { navController.navigate(NavRoute.Search) },
                    onNavigateToMyGames = { navController.navigate(NavRoute.MyGames) },
                    onNavigateToProfile = { navController.navigate(NavRoute.Profile) }
                )
            }
            composable<NavRoute.Conversations> {
                ucb.playswap.feature.chat.presentation.screen.ConversationsScreen(
                    onBack = { navController.popBackStack() },
                    onOpen = { navController.navigate(NavRoute.Chat(conversationId = it)) },
                    onNewChat = { navController.navigate(NavRoute.Search) },
                    onTabSelected = { tab -> when (tab) {
                        0 -> navController.navigate(NavRoute.HomeFeed) { popUpTo<NavRoute.HomeFeed> { inclusive = true } }
                        1 -> navController.navigate(NavRoute.Search)
                        2 -> navController.navigate(NavRoute.MyGames)
                        3 -> navController.navigate(NavRoute.ExchangesList)
                        4 -> navController.navigate(NavRoute.Profile)
                    } }
                )
            }
            composable<NavRoute.Chat> { backStackEntry ->
                val route = backStackEntry.toRoute<NavRoute.Chat>()
                ChatScreen(
                    onNavigateToChats = { navController.navigate(NavRoute.Conversations) { launchSingleTop = true } },
                    conversationId = route.conversationId, peerId = route.peerId, exchangeId = route.exchangeId,
                    onBack = { navController.popBackStack() },
                    onNavigateToHome = { navController.navigate(NavRoute.HomeFeed) { popUpTo<NavRoute.HomeFeed> { inclusive = true } } },
                    onNavigateToSearch = { navController.navigate(NavRoute.Search) },
                    onNavigateToMyGames = { navController.navigate(NavRoute.MyGames) },
                    onNavigateToExchanges = { navController.navigate(NavRoute.ExchangesList) },
                    onNavigateToProfile = { navController.navigate(NavRoute.Profile) }
                )
            }
            composable<NavRoute.Profile> {
                ProfileScreen(
                    onNavigateToChats = { navController.navigate(NavRoute.Conversations) { launchSingleTop = true } },
                    onBack = { navController.popBackStack() },
                    onNavigateSettings = { navController.navigate(NavRoute.Settings) },
                    onNavigateMyGames = { navController.navigate(NavRoute.MyGames) },
                    onNavigateToHome = { navController.navigate(NavRoute.HomeFeed) { popUpTo<NavRoute.HomeFeed> { inclusive = true } } },
                    onNavigateToSearch = { navController.navigate(NavRoute.Search) },
                    onNavigateToExchanges = { navController.navigate(NavRoute.ExchangesList) }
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
                    onNavigateToChats = { navController.navigate(NavRoute.Conversations) { launchSingleTop = true } },
                    preferences = preferences, preferencesVm = preferencesVm,
                    onBack = { navController.popBackStack() },
                    onLogout = { scope.launch { session.save(null) } },
                    onNavigateToHome = { navController.navigate(NavRoute.HomeFeed) { popUpTo<NavRoute.HomeFeed> { inclusive = true } } },
                    onNavigateToSearch = { navController.navigate(NavRoute.Search) },
                    onNavigateToMyGames = { navController.navigate(NavRoute.MyGames) },
                    onNavigateToExchanges = { navController.navigate(NavRoute.ExchangesList) },
                    onNavigateToProfile = { navController.navigate(NavRoute.Profile) }
                )
            }
        }
    }
}

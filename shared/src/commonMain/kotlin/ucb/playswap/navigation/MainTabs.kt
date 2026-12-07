package ucb.playswap.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import ucb.playswap.feature.chat.presentation.screen.ConversationsScreen
import ucb.playswap.feature.exchange.presentation.screen.ExchangesListScreen
import ucb.playswap.feature.game.presentation.screen.MyGamesScreen
import ucb.playswap.feature.home.presentation.screen.*
import kotlin.math.abs

private val tabOrder = listOf(0, 1, 2, 3, 5)
private const val HISTORY = "mainTabHistory"
private val LocalTabStep = staticCompositionLocalOf<((Int) -> Unit)?> { null }

internal fun NavHostController.openMainTab(tab: Int) {
    val home = getBackStackEntry<NavRoute.HomeFeed>()
    val handle = home.savedStateHandle
    val history = handle.get<IntArray>(HISTORY) ?: intArrayOf(0)
    if (tab != history.last()) {
        val prior = history.indexOf(tab)
        handle[HISTORY] = if (prior >= 0) history.copyOf(prior + 1) else history + tab
    }
    if (currentBackStackEntry != home) popBackStack<NavRoute.HomeFeed>(inclusive = false)
}

// Installed on tab bodies. Headers with editable fields, filter strips, detail screens
// and the system back-gesture edges keep their own input handlers.
@Composable
internal fun Modifier.mainTabSwipe(): Modifier {
    val step = LocalTabStep.current ?: return this
    val currentStep by rememberUpdatedState(step)
    return testTag("tab.body").pointerInput(Unit) {
        val edge = 24.dp.toPx()
        val threshold = 56.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.position.x < edge || down.position.x > size.width - edge) return@awaitEachGesture
            var horizontal = false
            do {
                val event = awaitPointerEvent()
                val change = event.changes.singleOrNull() ?: return@awaitEachGesture
                if (change.isConsumed) return@awaitEachGesture
                val delta = change.position - down.position
                if (!horizontal && abs(delta.y) > viewConfiguration.touchSlop && abs(delta.y) >= abs(delta.x))
                    return@awaitEachGesture
                if (abs(delta.x) > viewConfiguration.touchSlop && abs(delta.x) > 1.5f * abs(delta.y)) horizontal = true
                if (horizontal) {
                    change.consume()
                    if (!change.pressed && abs(delta.x) >= threshold) currentStep(if (delta.x < 0) 1 else -1)
                }
            } while (change.pressed)
        }
    }
}

@Composable
internal expect fun MainTabBackHandler(enabled: Boolean, onBack: () -> Unit)

@Composable
internal fun MainTabs(entry: NavBackStackEntry, nav: NavHostController) {
    val history by entry.savedStateHandle.getStateFlow(HISTORY, intArrayOf(0)).collectAsStateWithLifecycle()
    val selected = history.last()
    val holder = rememberSaveableStateHolder()
    val back = {
        if (history.size > 1) entry.savedStateHandle[HISTORY] = history.copyOf(history.size - 1)
        else nav.popBackStack()
        Unit
    }
    MainTabBackHandler(enabled = history.size > 1, onBack = back)
    val detail: (String) -> Unit = { nav.navigate(NavRoute.MatchDetail(it)) }
    Column(Modifier.fillMaxSize()) {
        AnimatedContent(selected, modifier = Modifier.weight(1f).fillMaxWidth()
            .consumeWindowInsets(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
            transitionSpec = {
                val direction = if (tabOrder.indexOf(targetState) > tabOrder.indexOf(initialState)) 1 else -1
                slideInHorizontally(tween(180)) { direction * it } togetherWith
                    slideOutHorizontally(tween(180)) { -direction * it }
            }, label = "main tabs") { tab ->
            holder.SaveableStateProvider(tab) {
                CompositionLocalProvider(LocalTabStep provides { step ->
                    tabOrder.getOrNull(tabOrder.indexOf(tab) + step)?.let(nav::openMainTab)
                }) {
                    when (tab) {
                        0 -> HomeFeedScreen({ nav.navigate(NavRoute.Notifications) }, detail)
                        1 -> SearchScreen(detail)
                        2 -> MyGamesScreen { nav.navigate(NavRoute.AddGame(it)) }
                        3 -> ExchangesListScreen(
                            onConversations = { nav.openMainTab(5) },
                            onExchangeChat = { nav.navigate(NavRoute.Chat(exchangeId = it)) })
                        5 -> ConversationsScreen(onBack = back,
                            onOpen = { nav.navigate(NavRoute.Chat(conversationId = it)) },
                            onNewChat = { nav.openMainTab(1) })
                    }
                }
            }
        }
        PlaySwapBottomNav(selected) { tab ->
            if (tab == 4) nav.navigate(NavRoute.Profile) else nav.openMainTab(tab)
        }
    }
}

package ucb.playswap.feature.chat.presentation.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.*
import ucb.playswap.feature.home.presentation.screen.PlaySwapBottomNav
import ucb.playswap.feature.chat.presentation.viewmodel.ConversationsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(onBack: () -> Unit, onOpen: (Long) -> Unit, vm: ConversationsViewModel = koinViewModel(),
    onTabSelected: (Int) -> Unit = {}, onNewChat: () -> Unit = {}) {
    val state by vm.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(vm) { vm.load(reset = true); onPauseOrDispose { } }
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(Res.string.chats_title)) }, navigationIcon = {
        IconButton(onClick = onBack) { BackIcon(Modifier.size(20.dp), MaterialTheme.colorScheme.onSurface) }
    }, actions = { TextButton(onClick = onNewChat) { Text(stringResource(Res.string.chat_new)) } }) },
        bottomBar = { PlaySwapBottomNav(currentTab = 5, onTabSelected = onTabSelected) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp)) {
            if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            state.error?.let { item { FailureText(it) } }
            if (state.items.isEmpty() && !state.busy && state.error == null) item {
                Text(stringResource(Res.string.conversations_empty))
                Spacer(Modifier.height(8.dp))
                Text(stringResource(Res.string.chat_start_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(state.items, key = { it.id }) { conversation ->
                ListItem(modifier = Modifier.clickable { onOpen(conversation.id) },
                    headlineContent = { Text(conversation.counterpartName) },
                    supportingContent = {
                        Column {
                            Text(when {
                                conversation.exchangeId == null -> stringResource(Res.string.chat_direct)
                                conversation.myTitles.isEmpty() -> stringResource(Res.string.chat_exchange)
                                else -> stringResource(Res.string.chat_games, conversation.myTitles.joinToString(), conversation.otherTitles.joinToString())
                            })
                            conversation.lastMessage?.let { message ->
                                Text(if (conversation.lastMessageIsMine) stringResource(Res.string.chat_you, message) else message,
                                    style = MaterialTheme.typography.bodySmall, maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                        }
                    },
                    trailingContent = { if (conversation.unreadCount > 0) Badge { Text(conversation.unreadCount.toString()) } })
            }
            if (!state.busy && (state.hasMore || state.error != null)) item {
                TextButton(onClick = { vm.load(reset = state.error != null) }) { Text(stringResource(if (state.error == null) Res.string.inbox_more else Res.string.retry)) }
            }
        }
    }
}

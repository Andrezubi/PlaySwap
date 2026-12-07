package ucb.playswap.feature.chat.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import edu.ucb.ds.components.cards.PrimaryOutlinedCard
import edu.ucb.ds.icons.BackIcon
import edu.ucb.ds.theme.PlaySwapDsTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.FailureText
import ucb.playswap.feature.chat.presentation.state.ConversationsEffect
import ucb.playswap.feature.chat.presentation.state.ConversationsEvent
import ucb.playswap.feature.chat.presentation.viewmodel.ConversationsViewModel
import ucb.playswap.navigation.mainTabSwipe

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    vm: ConversationsViewModel = koinViewModel(),
    onNewChat: () -> Unit = {}
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val colors = PlaySwapDsTheme.colors
    val spacing = PlaySwapDsTheme.spacing

    LaunchedEffect(vm, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { vm.observe() }
    }
    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                is ConversationsEffect.NavigateToConversation -> onOpen(effect.id)
                ConversationsEffect.NavigateToNewChat -> onNewChat()
                ConversationsEffect.NavigateBack -> onBack()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.chats_title)) },
                navigationIcon = {
                    IconButton(onClick = { vm.onEvent(ConversationsEvent.OnBack) }) {
                        BackIcon(Modifier.size(20.dp), colors.onSurface)
                    }
                },
                actions = {
                    TextButton(onClick = { vm.onEvent(ConversationsEvent.OnNewChat) }) {
                        Text(stringResource(Res.string.chat_new))
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).mainTabSwipe(),
            contentPadding = PaddingValues(spacing.large),
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            state.error?.let { item { FailureText(it) } }
            if (state.items.isEmpty() && !state.busy && state.error == null) {
                item {
                    Text(stringResource(Res.string.conversations_empty))
                    Spacer(Modifier.height(spacing.medium))
                    Text(stringResource(Res.string.chat_start_hint), color = colors.onSurfaceVariant)
                }
            }
            items(state.items, key = { it.id }) { conversation ->
                PrimaryOutlinedCard(
                    onClick = { vm.onEvent(ConversationsEvent.OnOpenConversation(conversation.id)) }
                ) {
                    ListItem(
                        leadingContent = {
                            Surface(shape = CircleShape, color = colors.secondary.copy(alpha = 0.12f)) {
                                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                    Text(conversation.counterpartName.take(1), color = colors.secondary)
                                }
                            }
                        },
                        headlineContent = { Text(conversation.counterpartName) },
                        supportingContent = {
                            Column {
                                Text(
                                    when {
                                        conversation.exchangeId == null -> stringResource(Res.string.chat_direct)
                                        conversation.myTitles.isEmpty() -> stringResource(Res.string.chat_exchange)
                                        else -> stringResource(
                                            Res.string.chat_games,
                                            conversation.myTitles.joinToString(),
                                            conversation.otherTitles.joinToString()
                                        )
                                    }
                                )
                                conversation.lastMessage?.let { message ->
                                    Text(
                                        if (conversation.lastMessageIsMine) {
                                            stringResource(Res.string.chat_you, message)
                                        } else {
                                            stringResource(
                                                Res.string.chat_author_preview,
                                                conversation.counterpartName,
                                                message
                                            )
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        trailingContent = {
                            if (conversation.unreadCount > 0) {
                                Badge { Text(conversation.unreadCount.toString()) }
                            }
                        }
                    )
                }
            }
            if (!state.busy && (state.hasMore || state.error != null)) {
                item {
                    TextButton(onClick = { vm.onEvent(ConversationsEvent.OnLoad(reset = state.error != null)) }) {
                        Text(stringResource(if (state.error == null) Res.string.inbox_more else Res.string.retry))
                    }
                }
            }
        }
    }
}

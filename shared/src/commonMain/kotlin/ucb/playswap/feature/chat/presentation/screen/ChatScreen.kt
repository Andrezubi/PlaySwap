package ucb.playswap.feature.chat.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import edu.ucb.ds.components.surfaces.PrimarySurface
import edu.ucb.ds.components.textfields.PrimaryTextField
import edu.ucb.ds.icons.BackIcon
import edu.ucb.ds.icons.SendIcon
import edu.ucb.ds.theme.PlaySwapDsTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.FailureText
import ucb.playswap.feature.chat.domain.model.ChatRules
import ucb.playswap.feature.chat.presentation.state.ChatEffect
import ucb.playswap.feature.chat.presentation.state.ChatEvent
import ucb.playswap.feature.chat.presentation.viewmodel.ChatViewModel
import ucb.playswap.feature.home.presentation.screen.PlaySwapBottomNav

@Composable
fun ChatScreen(
    onBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToMyGames: () -> Unit,
    onNavigateToExchanges: () -> Unit,
    onNavigateToProfile: () -> Unit,
    conversationId: Long = 0,
    peerId: Long = 0,
    exchangeId: Long = 0,
    vm: ChatViewModel = koinViewModel(),
    onRelatedExchanges: (Long) -> Unit = {},
    onNavigateToChats: () -> Unit = {}
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val sendLabel = stringResource(Res.string.chat_send)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val list = rememberLazyListState()
    val colors = PlaySwapDsTheme.colors
    val spacing = PlaySwapDsTheme.spacing
    val shapes = PlaySwapDsTheme.shapes

    LaunchedEffect(vm, lifecycle, conversationId, peerId, exchangeId) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            vm.observe(conversationId, peerId, exchangeId)
        }
    }
    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                ChatEffect.Sent -> list.animateScrollToItem(0)
                is ChatEffect.NavigateToRelatedExchanges -> onRelatedExchanges(effect.counterpartId)
                ChatEffect.NavigateBack -> onBack()
            }
        }
    }
    val newest = state.messages.firstOrNull()?.id
    LaunchedEffect(newest) { if (list.firstVisibleItemIndex <= 1) list.animateScrollToItem(0) }

    Scaffold(
        topBar = {
            Surface(color = colors.background) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = spacing.large, vertical = spacing.cardInner),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { vm.onEvent(ChatEvent.OnBack) }) {
                        BackIcon(Modifier.size(20.dp), colors.onBackground)
                    }
                    Surface(shape = CircleShape, color = colors.surfaceVariant, modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(state.conversation?.counterpartName?.take(1).orEmpty())
                        }
                    }
                    Spacer(Modifier.width(spacing.cardInner))
                    Text(
                        state.conversation?.counterpartName ?: stringResource(Res.string.chat),
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    state.conversation?.let { thread ->
                        TextButton(
                            modifier = Modifier.testTag("chat.related"),
                            onClick = { vm.onEvent(ChatEvent.OnRelatedExchanges(thread.counterpartId)) }
                        ) {
                            Text(stringResource(Res.string.bottom_exchanges))
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(Modifier.navigationBarsPadding().imePadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = spacing.large, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryTextField(
                        value = state.draft,
                        onValueChange = { vm.onEvent(ChatEvent.OnDraftChanged(it)) },
                        modifier = Modifier.weight(1f).testTag("chat.draft"),
                        maxLines = 4,
                        placeholder = { Text(stringResource(Res.string.chat_placeholder)) },
                        shape = shapes.pillMedium,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.secondary)
                    )
                    Spacer(Modifier.width(spacing.medium))
                    IconButton(
                        onClick = { vm.onEvent(ChatEvent.OnSend) },
                        modifier = Modifier.testTag("chat.send").semantics { contentDescription = sendLabel },
                        enabled = state.conversation != null && !state.sending && ChatRules.valid(state.draft)
                    ) {
                        if (state.sending) CircularProgressIndicator(Modifier.size(22.dp))
                        else SendIcon(modifier = Modifier.size(22.dp), color = colors.secondary)
                    }
                }
                PlaySwapBottomNav(
                    currentTab = 5,
                    onTabSelected = { tab ->
                        when (tab) {
                            0 -> onNavigateToHome()
                            1 -> onNavigateToSearch()
                            2 -> onNavigateToMyGames()
                            3 -> onNavigateToExchanges()
                            4 -> onNavigateToProfile()
                            5 -> onNavigateToChats()
                        }
                    }
                )
            }
        },
        containerColor = colors.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            (state.sendError ?: state.error)?.let { error ->
                Row(Modifier.padding(horizontal = spacing.large).testTag("chat.error")) {
                    FailureText(error)
                }
            }
            if (!state.loading && state.error == null && state.sendError == null && state.conversation != null && state.messages.isEmpty()) {
                Text(stringResource(Res.string.chat_empty), Modifier.padding(spacing.large))
            }
            LazyColumn(
                Modifier.fillMaxSize().testTag("chat.messages"),
                state = list,
                reverseLayout = true,
                contentPadding = PaddingValues(spacing.large),
                verticalArrangement = Arrangement.spacedBy(spacing.cardInner)
            ) {
                items(state.messages, key = { it.id }) { message ->
                    ChatMessageBubble(
                        message.content,
                        messageTime(message.sentAt),
                        message.isMine,
                        if (message.isMine) stringResource(if (message.isRead) Res.string.chat_read else Res.string.chat_sent) else null
                    )
                }
                if (state.hasOlder) {
                    item {
                        TextButton(
                            onClick = { vm.onEvent(ChatEvent.OnLoadOlder) },
                            enabled = !state.loadingHistory,
                            modifier = Modifier.testTag("chat.older")
                        ) {
                            Text(stringResource(Res.string.chat_older))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatMessageBubble(message: String, time: String, isUser: Boolean, status: String? = null) {
    val colors = PlaySwapDsTheme.colors
    val typography = PlaySwapDsTheme.typography
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
        PrimarySurface(
            shape = PlaySwapDsTheme.shapes.card,
            modifier = Modifier.widthIn(max = 320.dp),
            color = if (isUser) colors.secondary.copy(alpha = 0.2f) else colors.surface,
            border = if (isUser) BorderStroke(1.dp, colors.secondary) else null
        ) {
            Text(message, Modifier.padding(14.dp), style = typography.body)
        }
        Spacer(Modifier.height(PlaySwapDsTheme.spacing.small))
        Text(
            if (status == null) time else "$time · $status",
            style = typography.caption,
            color = colors.onSurfaceVariant
        )
    }
}

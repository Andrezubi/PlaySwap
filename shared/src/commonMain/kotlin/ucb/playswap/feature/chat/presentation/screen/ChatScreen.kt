package ucb.playswap.feature.chat.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.*
import ucb.playswap.feature.chat.domain.model.ChatRules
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
    conversationId: Long = 0, peerId: Long = 0, exchangeId: Long = 0,
    vm: ChatViewModel = koinViewModel(),
    onRelatedExchanges: (Long) -> Unit = {},
    onNavigateToChats: () -> Unit = {}
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val sendLabel = stringResource(Res.string.chat_send)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val list = rememberLazyListState()
    LaunchedEffect(vm, lifecycle, conversationId, peerId, exchangeId) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { vm.observe(conversationId, peerId, exchangeId) }
    }
    LaunchedEffect(vm) { vm.effects.collect { list.animateScrollToItem(0) } }
    val newest = state.messages.firstOrNull()?.id
    LaunchedEffect(newest) { if (list.firstVisibleItemIndex <= 1) list.animateScrollToItem(0) }
    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { BackIcon(Modifier.size(20.dp), MaterialTheme.colorScheme.onBackground) }
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) { Text(state.conversation?.counterpartName?.take(1).orEmpty()) }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(state.conversation?.counterpartName ?: stringResource(Res.string.chat),
                        modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    state.conversation?.let { thread ->
                        TextButton(modifier = Modifier.testTag("chat.related"), onClick = { onRelatedExchanges(thread.counterpartId) }) {
                            Text(stringResource(Res.string.bottom_exchanges))
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(Modifier.navigationBarsPadding().imePadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = state.draft, onValueChange = vm::draft,
                        modifier = Modifier.weight(1f).testTag("chat.draft"), maxLines = 4,
                        placeholder = { Text(stringResource(Res.string.chat_placeholder)) },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.secondary))
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = vm::send, modifier = Modifier.testTag("chat.send").semantics { contentDescription = sendLabel },
                        enabled = state.conversation != null && !state.sending && ChatRules.valid(state.draft)) {
                        if (state.sending) CircularProgressIndicator(Modifier.size(22.dp))
                        else SendIcon(modifier = Modifier.size(22.dp), color = MaterialTheme.colorScheme.secondary)
                    }
                }
                PlaySwapBottomNav(currentTab = 5, onTabSelected = { tab -> when (tab) {
                    0 -> onNavigateToHome(); 1 -> onNavigateToSearch(); 2 -> onNavigateToMyGames()
                    3 -> onNavigateToExchanges(); 4 -> onNavigateToProfile()

                        5 -> onNavigateToChats()
                    } })
            }
        }, containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            (state.sendError ?: state.error)?.let { error -> Row(Modifier.padding(horizontal = 16.dp).testTag("chat.error")) {
                FailureText(error)
            } }
            if (!state.loading && state.error == null && state.sendError == null && state.conversation != null && state.messages.isEmpty()) {
                Text(stringResource(Res.string.chat_empty), Modifier.padding(16.dp))
            }
            LazyColumn(Modifier.fillMaxSize().testTag("chat.messages"), state = list, reverseLayout = true,
                contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.messages, key = { it.id }) { message ->
                    ChatMessageBubble(message.content, messageTime(message.sentAt), message.isMine,
                        if (message.isMine) stringResource(if (message.isRead) Res.string.chat_read else Res.string.chat_sent) else null)
                }
                if (state.hasOlder) item {
                    TextButton(onClick = vm::older, enabled = !state.loadingHistory, modifier = Modifier.testTag("chat.older")) {
                        Text(stringResource(Res.string.chat_older))
                    }
                }
            }
        }
    }
}

@Composable
fun ChatMessageBubble(message: String, time: String, isUser: Boolean, status: String? = null) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
        Surface(shape = RoundedCornerShape(16.dp), modifier = Modifier.widthIn(max = 320.dp),
            color = if (isUser) MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
            border = if (isUser) BorderStroke(1.dp, MaterialTheme.colorScheme.secondary) else null) {
            Text(message, Modifier.padding(14.dp), fontSize = 14.sp, lineHeight = 20.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(if (status == null) time else "$time · $status", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

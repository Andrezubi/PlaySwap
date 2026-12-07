package ucb.playswap.feature.notification.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import playswap.shared.generated.resources.*
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.core.theme.FailureText
import ucb.playswap.feature.notification.domain.*

data class NotificationState(
    val items: List<NotificationItem> = emptyList(),
    val nextPage: Int = 1,
    val hasMore: Boolean = true,
    val busy: Boolean = false,
    val error: Failure? = null
)

class NotificationViewModel(private val repository: NotificationRepository) : ViewModel() {
    private val mutable = MutableStateFlow(NotificationState())
    val state = mutable.asStateFlow()

    fun loadMore() = execute {
        val previous = state.value
        if (previous.hasMore) {
            val page = repository.page(previous.nextPage)
            val items = (previous.items + page.items).distinctBy { it.id }
            mutable.update {
                it.copy(items = items, nextPage = it.nextPage + 1,
                    hasMore = page.items.isNotEmpty() && items.size < page.totalCount)
            }
        }
    }

    fun markRead(id: Long) = execute {
        repository.markRead(id)
        mutable.update { state -> state.copy(items = state.items.map { item ->
            if (item.id == id) item.copy(read = true) else item
        }) }
    }

    private fun execute(action: suspend () -> Unit) {
        if (state.value.busy) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutable.update { it.copy(error = (error as? ApiFailure)?.reason ?: Failure.Server) }
            } finally {
                mutable.update { it.copy(busy = false) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(onBack: () -> Unit, vm: NotificationViewModel = koinViewModel(), onOpenConversation: (Long) -> Unit = {}) {
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { if (vm.state.value.nextPage == 1) vm.loadMore() }
    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(Res.string.inbox_title)) }, navigationIcon = {
            IconButton(onClick = onBack) {
                ucb.playswap.core.theme.BackIcon(Modifier.size(24.dp), MaterialTheme.colorScheme.onSurface)
            }
        })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp)) {
            if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            state.error?.let { error -> item { FailureText(error) } }
            if (state.items.isEmpty() && !state.busy && !state.hasMore) {
                item { Text(stringResource(Res.string.inbox_empty)) }
            }
            items(state.items, key = { it.id }) { notification ->
                val message = when (notification.type) {
                    "ExchangeProposed" -> Res.string.inbox_proposed
                    "ExchangeAccepted" -> Res.string.inbox_accepted
                    "NewMessage" -> Res.string.inbox_new_message
                    else -> Res.string.inbox_other
                }
                ListItem(modifier = Modifier.testTag("inbox.item.${notification.id}").clickable(
                    enabled = notification.type == "NewMessage" && notification.referenceId != null
                ) { notification.referenceId?.let(onOpenConversation) }, headlineContent = { Text(stringResource(message)) }, trailingContent = {
                    if (!notification.read) {
                        TextButton(modifier = Modifier.testTag("inbox.read.${notification.id}"), enabled = !state.busy, onClick = { vm.markRead(notification.id) }) {
                            Text(stringResource(Res.string.inbox_read))
                        }
                    }
                })
            }
            if (state.hasMore && !state.busy) item {
                TextButton(onClick = vm::loadMore) {
                    Text(stringResource(if (state.error == null) Res.string.inbox_more else Res.string.retry))
                }
            }
        }
    }
}

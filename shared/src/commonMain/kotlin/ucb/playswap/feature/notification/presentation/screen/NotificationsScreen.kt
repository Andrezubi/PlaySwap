package ucb.playswap.feature.notification.presentation.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.ucb.ds.icons.BackIcon
import edu.ucb.ds.theme.PlaySwapDsTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.FailureText
import ucb.playswap.feature.notification.presentation.viewmodel.NotificationEffect
import ucb.playswap.feature.notification.presentation.viewmodel.NotificationEvent
import ucb.playswap.feature.notification.presentation.viewmodel.NotificationViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    vm: NotificationViewModel = koinViewModel(),
    onOpenConversation: (Long) -> Unit = {}
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val colors = PlaySwapDsTheme.colors

    LaunchedEffect(vm) {
        if (vm.state.value.nextPage == 1) vm.onEvent(NotificationEvent.OnLoadMore)
    }
    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                is NotificationEffect.OpenConversation -> onOpenConversation(effect.conversationId)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.inbox_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        BackIcon(Modifier.size(24.dp), colors.onSurface)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(PlaySwapDsTheme.spacing.large)
        ) {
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
                ListItem(
                    modifier = Modifier
                        .testTag("inbox.item.${notification.id}")
                        .clickable(
                            enabled = notification.type == "NewMessage" && notification.referenceId != null
                        ) {
                            vm.onEvent(NotificationEvent.OnNotificationClicked(notification))
                        },
                    headlineContent = { Text(stringResource(message)) },
                    trailingContent = {
                        if (!notification.read) {
                            TextButton(
                                modifier = Modifier.testTag("inbox.read.${notification.id}"),
                                enabled = !state.busy,
                                onClick = { vm.onEvent(NotificationEvent.OnMarkRead(notification.id)) }
                            ) {
                                Text(stringResource(Res.string.inbox_read))
                            }
                        }
                    }
                )
            }
            if (state.hasMore && !state.busy) {
                item {
                    TextButton(onClick = { vm.onEvent(NotificationEvent.OnLoadMore) }) {
                        Text(stringResource(if (state.error == null) Res.string.inbox_more else Res.string.retry))
                    }
                }
            }
        }
    }
}

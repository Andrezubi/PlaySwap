package ucb.playswap.feature.exchange.presentation.screen

import ucb.playswap.navigation.mainTabSwipe
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.stringResource
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeViewModel
import ucb.playswap.feature.exchange.presentation.component.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import kotlin.time.Clock
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.*

@Composable
fun RequestFormScreen(
    gameId: String,
    onBack: () -> Unit,
    onSubmitRequest: () -> Unit,
    viewModel: ExchangeViewModel = koinViewModel(),
    initialOfferedId: Long? = null,
    initialRequestedId: Long? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var custom by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(gameId, initialOfferedId, initialRequestedId) {
        viewModel.loadForm(gameId.toLong(), initialOfferedId, initialRequestedId)
        viewModel.refreshParameters()
    }
    LaunchedEffect(viewModel) { viewModel.confirmation.collect { onSubmitRequest() } }
    if (custom) {
        val picker = rememberDatePickerState()
        val today = Clock.System.now().toEpochMilliseconds() / 86_400_000L
        val days = picker.selectedDateMillis?.let { (it / 86_400_000L - today).toInt() }
        DatePickerDialog(onDismissRequest = { custom = false }, confirmButton = {
            TextButton(enabled = days != null && days in 1..state.parameters.maxCustomDuration, onClick = {
                days?.let(viewModel::duration)
                custom = false
            }) { Text(stringResource(Res.string.done)) }
        }) { DatePicker(picker) }
    }

    Scaffold(
        topBar = {
            Box(modifier = Modifier.statusBarsPadding()) {
                TopAppBar(
                    title = { Text(stringResource(Res.string.request), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            BackIcon(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onBackground)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).navigationBarsPadding().padding(ScreenPadding)) {
            LoadStatus(state) { viewModel.loadForm(gameId.toLong()) }
            Text(stringResource(Res.string.terms, state.target?.ownerName.orEmpty()), fontSize = 13.sp)
            Spacer(Modifier.height(24.dp))
            Text(stringResource(Res.string.recommended), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.parameters.durationOptions.forEach { days ->
                    FilterChip(modifier = Modifier.testTag("duration.$days"), selected = state.days == days, onClick = { viewModel.duration(days) },
                        label = { Text(stringResource(Res.string.days, days)) })
                }
                FilterChip(selected = state.days !in state.parameters.durationOptions, onClick = { custom = true },
                    label = { Text(if (state.days in state.parameters.durationOptions) stringResource(Res.string.custom)
                        else stringResource(Res.string.days, state.days)) })
            }
            Spacer(Modifier.height(16.dp))
            Card(modifier = Modifier.fillMaxWidth().weight(1f), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                    state.target?.let { target ->
                        Text(stringResource(Res.string.choose_theirs, target.ownerName), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.theirCopies.forEach { copy ->
                                val selected = copy.id in state.requested
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.selectRequested(copy.id) },
                                    leadingIcon = if (selected) {
                                        { CheckIcon(Modifier.size(16.dp), MaterialTheme.colorScheme.primary) }
                                    } else null,
                                    label = {
                                        Column(Modifier.padding(vertical = 2.dp)) {
                                            Text(copy.title)
                                            Text(copy.console, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                    Text(stringResource(Res.string.choose_yours), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.copies.forEach { copy ->
                            val selected = copy.id in state.offered
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.select(copy.id) },
                                leadingIcon = if (selected) {
                                    { CheckIcon(Modifier.size(16.dp), MaterialTheme.colorScheme.secondary) }
                                } else null,
                                label = {
                                    Column(Modifier.padding(vertical = 2.dp)) {
                                        Text(copy.title)
                                        Text(copy.console, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            )
                        }
                    }
                    if (!state.busy && state.copies.isEmpty()) Text(stringResource(Res.string.empty_copies))
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            PlaySwapAction(stringResource(Res.string.submit), viewModel::submit, Modifier.testTag("proposal.submit"),
                enabled = state.target != null && !state.busy && state.offered.isNotEmpty() && state.requested.isNotEmpty())
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(26.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(stringResource(Res.string.cancel), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            }
        }
    }
}

@Composable
fun RequestSentScreen(
    onNavigateHome: () -> Unit
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(100.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(80.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    CheckIcon(modifier = Modifier.size(28.dp), color = MaterialTheme.colorScheme.secondary)
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
            Text(stringResource(Res.string.sent), modifier = Modifier.testTag("proposal.confirmation"), style = ExchangeHeading, color = MaterialTheme.colorScheme.onBackground)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                stringResource(Res.string.sent_message),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(48.dp))
            PlaySwapAction(stringResource(Res.string.home), onNavigateHome)
        }
    }
}

@Composable
fun ExchangesListScreen(
    onConversations: () -> Unit,
    onExchangeChat: (Long) -> Unit,
    counterpartId: Long? = null,
    onBack: (() -> Unit)? = null
) {
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    val tabs = listOf("pending", "active", "history")
    val vm = koinViewModel<ExchangeViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()
    androidx.lifecycle.compose.LifecycleResumeEffect(selectedTab, counterpartId) {
        vm.list(tabs[selectedTab], counterpartId)
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).statusBarsPadding().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    onBack?.let { back ->
                        IconButton(onClick = back) { BackIcon(Modifier.size(20.dp), MaterialTheme.colorScheme.onSurface) }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(if (counterpartId == null) Res.string.list_title else Res.string.related_exchanges), style = ExchangeHeading, color = MaterialTheme.colorScheme.onBackground)
                        Text(stringResource(Res.string.list_sub), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val chats = stringResource(Res.string.conversations)
                    IconButton(onClick = onConversations, modifier = Modifier.semantics { contentDescription = chats }) {
                        ChatIcon(Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface).padding(3.dp)) {
                    TabItem(stringResource(Res.string.pending), selectedTab == 0, !state.changingExchange) { selectedTab = 0 }
                    TabItem(stringResource(Res.string.active), selectedTab == 1, !state.changingExchange) { selectedTab = 1 }
                    TabItem(stringResource(Res.string.history), selectedTab == 2, !state.changingExchange) { selectedTab = 2 }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding).mainTabSwipe().padding(horizontal = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                LoadStatus(state) { vm.list(tabs[selectedTab], counterpartId) }
                if (!state.busy && state.error == null && state.exchanges.isEmpty()) Text(stringResource(Res.string.empty_rows))
            }
            items(state.exchanges, key = { it.id }) { row ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center) {
                                Text(row.counterpart.take(1), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(row.counterpart, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            val accent = when (row.status) {
                                "Pending" -> MaterialTheme.colorScheme.primary
                                "Rejected" -> MaterialTheme.colorScheme.error
                                "Cancelled" -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.secondary
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = accent.copy(alpha = 0.15f)) {
                                Text(stringResource(when (row.status) {
                                    "Accepted" -> Res.string.accepted
                                    "Rejected" -> Res.string.rejected
                                    "Cancelled" -> Res.string.cancelled
                                    "Completed" -> Res.string.completed
                                    else -> Res.string.waiting
                                }), Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontSize = 11.sp, color = accent)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.align(Alignment.Top).widthIn(max = 80.dp)) {
                                row.offered.forEach { title ->
                                    Cover(title, Modifier.size(60.dp, 80.dp))
                                    Text(title, fontSize = 12.sp)
                                }
                            }
                            RepeatIcon(Modifier.size(20.dp), MaterialTheme.colorScheme.secondary)
                            Column(Modifier.align(Alignment.Top).widthIn(max = 80.dp)) {
                                row.requested.forEach { title ->
                                    Cover(title, Modifier.size(60.dp, 80.dp))
                                    Text(title, fontSize = 12.sp)
                                }
                            }
                            row.remainingDays(Clock.System.now())?.let { days ->
                                Text(if (days < 0) stringResource(Res.string.overdue) else stringResource(Res.string.remaining, days),
                                    Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        TextButton(onClick = { onExchangeChat(row.id) }) { Text(stringResource(Res.string.chat)) }
                        if (row.canAccept) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { vm.reject(row.id) }, enabled = !state.busy) {
                                    Text(stringResource(Res.string.reject))
                                }
                                Button(onClick = { vm.accept(row.id) }, enabled = !state.busy) {
                                    Text(stringResource(Res.string.accept))
                                }
                            }
                        }
                        if (row.status == "Accepted") {
                            if (row.returnConfirmedByMe) Text(stringResource(Res.string.awaiting_return))
                            else Button(onClick = { vm.confirmReturn(row.id) }, enabled = !state.busy,
                                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)) {
                                Text(stringResource(Res.string.confirm_return))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.TabItem(title: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.secondary
    Surface(selected = selected, enabled = enabled, onClick = onClick, modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.12f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accent) else null) {
        Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(title, fontWeight = FontWeight.Bold, color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
    }
}

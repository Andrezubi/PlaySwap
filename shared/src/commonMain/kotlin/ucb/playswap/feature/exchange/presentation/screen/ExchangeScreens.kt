package ucb.playswap.feature.exchange.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.ucb.ds.components.buttons.PrimaryButton
import edu.ucb.ds.components.buttons.PrimaryOutlinedButton
import edu.ucb.ds.components.cards.PrimaryCard
import edu.ucb.ds.components.lists.PrimaryChip
import edu.ucb.ds.components.lists.PrimarySegmentTab
import edu.ucb.ds.components.surfaces.PrimaryTopBar
import edu.ucb.ds.icons.BackIcon
import edu.ucb.ds.icons.ChatIcon
import edu.ucb.ds.icons.CheckIcon
import edu.ucb.ds.icons.RepeatIcon
import edu.ucb.ds.theme.PlaySwapDsTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import playswap.shared.generated.resources.*
import ucb.playswap.feature.exchange.presentation.component.Cover
import ucb.playswap.feature.exchange.presentation.component.LoadStatus
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeEffect
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeEvent
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeViewModel
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangesListEffect
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangesListEvent
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangesListViewModel
import ucb.playswap.feature.exchange.presentation.viewmodel.RequestSentEffect
import ucb.playswap.feature.exchange.presentation.viewmodel.RequestSentEvent
import ucb.playswap.feature.exchange.presentation.viewmodel.RequestSentViewModel
import ucb.playswap.navigation.mainTabSwipe
import kotlin.time.Clock

@OptIn(ExperimentalMaterial3Api::class)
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
    val colors = PlaySwapDsTheme.colors
    val spacing = PlaySwapDsTheme.spacing
    val shapes = PlaySwapDsTheme.shapes

    LaunchedEffect(gameId, initialOfferedId, initialRequestedId) {
        viewModel.onEvent(ExchangeEvent.OnLoadForm(gameId.toLong(), initialOfferedId, initialRequestedId))
        viewModel.onEvent(ExchangeEvent.OnRefreshParameters)
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ExchangeEffect.Submitted -> onSubmitRequest()
            }
        }
    }

    if (state.showCustomDatePicker) {
        val picker = rememberDatePickerState()
        val today = Clock.System.now().toEpochMilliseconds() / 86_400_000L
        val days = picker.selectedDateMillis?.let { (it / 86_400_000L - today).toInt() }
        DatePickerDialog(
            onDismissRequest = { viewModel.onEvent(ExchangeEvent.OnDismissCustomDuration) },
            confirmButton = {
                TextButton(
                    enabled = days != null && days in 1..state.parameters.maxCustomDuration,
                    onClick = {
                        days?.let { viewModel.onEvent(ExchangeEvent.OnSelectDuration(it)) }
                        viewModel.onEvent(ExchangeEvent.OnDismissCustomDuration)
                    }
                ) { Text(stringResource(Res.string.done)) }
            }
        ) { DatePicker(picker) }
    }

    Scaffold(
        topBar = {
            PrimaryTopBar(
                title = stringResource(Res.string.request),
                onBack = onBack
            )
        },
        containerColor = colors.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .padding(spacing.screen)
        ) {
            LoadStatus(state) { viewModel.onEvent(ExchangeEvent.OnLoadForm(gameId.toLong())) }
            Text(stringResource(Res.string.terms, state.target?.ownerName.orEmpty()), style = PlaySwapDsTheme.typography.bodySmall)
            Spacer(Modifier.height(spacing.xLarge))
            Text(stringResource(Res.string.recommended), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
                state.parameters.durationOptions.forEach { days ->
                    PrimaryChip(
                        label = stringResource(Res.string.days, days),
                        selected = state.days == days,
                        modifier = Modifier.testTag("duration.$days"),
                        onClick = { viewModel.onEvent(ExchangeEvent.OnSelectDuration(days)) }
                    )
                }
                PrimaryChip(
                    label = if (state.days in state.parameters.durationOptions) {
                        stringResource(Res.string.custom)
                    } else {
                        stringResource(Res.string.days, state.days)
                    },
                    selected = state.days !in state.parameters.durationOptions,
                    onClick = { viewModel.onEvent(ExchangeEvent.OnOpenCustomDuration) }
                )
            }
            Spacer(Modifier.height(spacing.large))
            PrimaryCard(
                modifier = Modifier.weight(1f),
                shape = shapes.card
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(spacing.large)) {
                    state.target?.let { target ->
                        Text(
                            stringResource(Res.string.choose_theirs, target.ownerName),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.medium), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.theirCopies.forEach { copy ->
                                PrimaryChip(
                                    label = copy.title,
                                    selected = copy.id in state.requested,
                                    onClick = { viewModel.onEvent(ExchangeEvent.OnSelectRequested(copy.id)) }
                                )
                            }
                        }
                        Spacer(Modifier.height(spacing.large))
                    }
                    Text(
                        stringResource(Res.string.choose_yours),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.secondary
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.medium), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.copies.forEach { copy ->
                            PrimaryChip(
                                label = copy.title,
                                selected = copy.id in state.offered,
                                onClick = { viewModel.onEvent(ExchangeEvent.OnToggleOffered(copy.id)) }
                            )
                        }
                    }
                    if (!state.busy && state.copies.isEmpty()) Text(stringResource(Res.string.empty_copies))
                }
            }
            Spacer(modifier = Modifier.height(spacing.large))
            PrimaryButton(
                label = stringResource(Res.string.submit),
                onClick = { viewModel.onEvent(ExchangeEvent.OnSubmit) },
                modifier = Modifier.testTag("proposal.submit"),
                enabled = state.target != null && !state.busy && state.offered.isNotEmpty() && state.requested.isNotEmpty()
            )
            Spacer(modifier = Modifier.height(10.dp))
            PrimaryOutlinedButton(
                label = stringResource(Res.string.cancel),
                onClick = onBack
            )
        }
    }
}

@Composable
fun RequestSentScreen(
    onNavigateHome: () -> Unit,
    viewModel: RequestSentViewModel = koinViewModel()
) {
    val colors = PlaySwapDsTheme.colors
    val typography = PlaySwapDsTheme.typography
    val spacing = PlaySwapDsTheme.spacing

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                RequestSentEffect.NavigateHome -> onNavigateHome()
            }
        }
    }

    Scaffold(containerColor = colors.background) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(spacing.xLarge),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(100.dp).clip(CircleShape).background(colors.secondary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(80.dp).clip(CircleShape).background(colors.secondary.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    CheckIcon(modifier = Modifier.size(28.dp), color = colors.secondary)
                }
            }
            Spacer(modifier = Modifier.height(spacing.xxLarge))
            Text(
                stringResource(Res.string.sent),
                modifier = Modifier.testTag("proposal.confirmation"),
                style = typography.heading,
                color = colors.onBackground
            )
            Spacer(modifier = Modifier.height(spacing.cardInner))
            Text(
                stringResource(Res.string.sent_message),
                style = typography.body,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(48.dp))
            PrimaryButton(
                label = stringResource(Res.string.home),
                onClick = { viewModel.onEvent(RequestSentEvent.OnNavigateHome) }
            )
        }
    }
}

@Composable
fun ExchangesListScreen(
    onConversations: () -> Unit,
    onExchangeChat: (Long) -> Unit,
    counterpartId: Long? = null,
    onBack: (() -> Unit)? = null,
    vm: ExchangesListViewModel = koinViewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val colors = PlaySwapDsTheme.colors
    val typography = PlaySwapDsTheme.typography
    val spacing = PlaySwapDsTheme.spacing
    val shapes = PlaySwapDsTheme.shapes

    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                is ExchangesListEffect.NavigateToExchangeChat -> onExchangeChat(effect.exchangeId)
                ExchangesListEffect.NavigateToConversations -> onConversations()
                ExchangesListEffect.NavigateBack -> onBack?.invoke()
            }
        }
    }

    LifecycleResumeEffect(counterpartId) {
        vm.onEvent(ExchangesListEvent.OnResume(counterpartId))
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .statusBarsPadding()
                    .padding(spacing.screen)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    onBack?.let {
                        IconButton(onClick = { vm.onEvent(ExchangesListEvent.OnBack) }) {
                            BackIcon(Modifier.size(20.dp), colors.onSurface)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(if (counterpartId == null) Res.string.list_title else Res.string.related_exchanges),
                            style = typography.heading,
                            color = colors.onBackground
                        )
                        Text(stringResource(Res.string.list_sub), style = typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    val chats = stringResource(Res.string.conversations)
                    IconButton(
                        onClick = { vm.onEvent(ExchangesListEvent.OnOpenConversations) },
                        modifier = Modifier.semantics { contentDescription = chats }
                    ) {
                        ChatIcon(Modifier.size(20.dp), colors.onSurfaceVariant)
                    }
                }
                Spacer(modifier = Modifier.height(spacing.large))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shapes.input)
                        .background(colors.surface)
                        .padding(3.dp)
                ) {
                    PrimarySegmentTab(stringResource(Res.string.pending), state.selectedTab == 0, !state.changingExchange) {
                        vm.onEvent(ExchangesListEvent.OnSelectTab(0, counterpartId))
                    }
                    PrimarySegmentTab(stringResource(Res.string.active), state.selectedTab == 1, !state.changingExchange) {
                        vm.onEvent(ExchangesListEvent.OnSelectTab(1, counterpartId))
                    }
                    PrimarySegmentTab(stringResource(Res.string.history), state.selectedTab == 2, !state.changingExchange) {
                        vm.onEvent(ExchangesListEvent.OnSelectTab(2, counterpartId))
                    }
                }
            }
        },
        containerColor = colors.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .mainTabSwipe()
                .padding(horizontal = spacing.screen),
            verticalArrangement = Arrangement.spacedBy(spacing.large)
        ) {
            item {
                LoadStatus(state.busy, state.error) { vm.onEvent(ExchangesListEvent.OnRetry(counterpartId)) }
                if (!state.busy && state.error == null && state.exchanges.isEmpty()) {
                    Text(stringResource(Res.string.empty_rows))
                }
            }
            items(state.exchanges, key = { it.id }) { row ->
                PrimaryCard(
                    shape = shapes.cardLarge,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
                    containerColor = colors.surface
                ) {
                    Column(Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.cardInner)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(36.dp).clip(CircleShape).background(colors.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(row.counterpart.take(1), color = colors.onSurfaceVariant)
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(row.counterpart, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            val accent = when (row.status) {
                                "Pending" -> colors.primary
                                "Rejected" -> colors.error
                                "Cancelled" -> colors.onSurfaceVariant
                                else -> colors.secondary
                            }
                            Surface(shape = shapes.small, color = accent.copy(alpha = 0.15f)) {
                                Text(
                                    stringResource(
                                        when (row.status) {
                                            "Accepted" -> Res.string.accepted
                                            "Rejected" -> Res.string.rejected
                                            "Cancelled" -> Res.string.cancelled
                                            "Completed" -> Res.string.completed
                                            else -> Res.string.waiting
                                        }
                                    ),
                                    Modifier.padding(horizontal = spacing.medium, vertical = spacing.small),
                                    fontSize = 11.sp,
                                    color = accent
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.align(Alignment.Top).widthIn(max = 80.dp)) {
                                row.offered.forEach { title ->
                                    Cover(title, Modifier.size(60.dp, 80.dp))
                                    Text(title, style = typography.label)
                                }
                            }
                            RepeatIcon(Modifier.size(20.dp), colors.secondary)
                            Column(Modifier.align(Alignment.Top).widthIn(max = 80.dp)) {
                                row.requested.forEach { title ->
                                    Cover(title, Modifier.size(60.dp, 80.dp))
                                    Text(title, style = typography.label)
                                }
                            }
                            row.remainingDays(Clock.System.now())?.let { days ->
                                Text(
                                    if (days < 0) stringResource(Res.string.overdue) else stringResource(Res.string.remaining, days),
                                    Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        TextButton(onClick = { vm.onEvent(ExchangesListEvent.OnOpenExchangeChat(row.id)) }) {
                            Text(stringResource(Res.string.chat))
                        }
                        if (row.canAccept) {
                            Row(horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
                                OutlinedButton(
                                    onClick = { vm.onEvent(ExchangesListEvent.OnReject(row.id)) },
                                    enabled = !state.busy
                                ) {
                                    Text(stringResource(Res.string.reject))
                                }
                                Button(
                                    onClick = { vm.onEvent(ExchangesListEvent.OnAccept(row.id)) },
                                    enabled = !state.busy
                                ) {
                                    Text(stringResource(Res.string.accept))
                                }
                            }
                        }
                        if (row.status == "Accepted") {
                            if (row.returnConfirmedByMe) {
                                Text(stringResource(Res.string.awaiting_return))
                            } else {
                                Button(
                                    onClick = { vm.onEvent(ExchangesListEvent.OnConfirmReturn(row.id)) },
                                    enabled = !state.busy,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = shapes.input,
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.secondary)
                                ) {
                                    Text(stringResource(Res.string.confirm_return))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

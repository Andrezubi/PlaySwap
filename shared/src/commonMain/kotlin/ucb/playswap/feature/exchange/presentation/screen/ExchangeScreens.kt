package ucb.playswap.feature.exchange.presentation.screen

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.stringResource
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeViewModel
import ucb.playswap.feature.exchange.presentation.component.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import kotlin.time.Clock
import kotlin.time.Instant
import androidx.compose.runtime.saveable.rememberSaveable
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
import ucb.playswap.feature.home.presentation.screen.PlaySwapBottomNav

@Composable
fun RequestFormScreen(
    gameId: String,
    onBack: () -> Unit,
    onSubmitRequest: () -> Unit,
    viewModel: ExchangeViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var custom by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(gameId) {
        viewModel.loadForm(gameId.toLong())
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
                    title = { Text(stringResource(Res.string.request), color = Color.White, fontWeight = FontWeight.Bold) },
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
        Column(modifier = Modifier.fillMaxSize().padding(padding).navigationBarsPadding().padding(20.dp)) {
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
            Spacer(Modifier.height(24.dp))
            Card(modifier = Modifier.fillMaxWidth().weight(1f, fill = false), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                    Text(stringResource(Res.string.games_selected), fontSize = 11.sp)
                    state.target?.let { target ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Cover(target.title)
                            Text(target.title, Modifier.padding(8.dp))
                        }
                    }
                    Text(stringResource(Res.string.choose))
                    state.copies.forEach { copy ->
                        FilterChip(selected = copy.id in state.offered, onClick = { viewModel.select(copy.id) },
                            label = { Text(copy.title) })
                    }
                    if (!state.busy && state.copies.isEmpty()) Text(stringResource(Res.string.empty_copies))
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            val gradientBrush = Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.primary))
            Button(
                onClick = viewModel::submit,
                enabled = state.target != null && !state.busy && state.offered.isNotEmpty(),
                modifier = Modifier.testTag("proposal.submit").fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(gradientBrush),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Text(stringResource(Res.string.submit), fontWeight = FontWeight.Bold, color = Color.White)
            }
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
            Text(stringResource(Res.string.sent), modifier = Modifier.testTag("proposal.confirmation"), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                stringResource(Res.string.sent_message),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(48.dp))
            val gradientBrush = Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.primary))
            Button(
                onClick = onNavigateHome,
                modifier = Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(gradientBrush),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Text(stringResource(Res.string.home), fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
fun ExchangesListScreen(
    onBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToMyGames: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    val tabs = listOf("pending", "active", "history")
    val vm = koinViewModel<ExchangeViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(selectedTab) { vm.list(tabs[selectedTab]) }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).statusBarsPadding().padding(20.dp)) {
                Text(stringResource(Res.string.list_title), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text(stringResource(Res.string.list_sub), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    TabItem(stringResource(Res.string.pending), selectedTab == 0) { if (!state.busy) selectedTab = 0 }
                    TabItem(stringResource(Res.string.active), selectedTab == 1) { if (!state.busy) selectedTab = 1 }
                    TabItem(stringResource(Res.string.history), selectedTab == 2) { if (!state.busy) selectedTab = 2 }
                }
            }
        },
        bottomBar = {
            PlaySwapBottomNav(
                currentTab = 3,
                onTabSelected = { tab ->
                    when (tab) {
                        0 -> onNavigateToHome()
                        1 -> onNavigateToSearch()
                        2 -> onNavigateToMyGames()
                        4 -> onNavigateToProfile()
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                LoadStatus(state) { vm.list(tabs[selectedTab]) }
                if (!state.busy && state.error == null && state.exchanges.isEmpty()) Text(stringResource(Res.string.empty_rows))
            }
            items(state.exchanges, key = { it.id }) { row ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(row.counterpart, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(when (row.status) {
                            "Accepted" -> Res.string.accepted
                            "Rejected" -> Res.string.rejected
                            "Cancelled" -> Res.string.cancelled
                            "Completed" -> Res.string.completed
                            else -> Res.string.waiting
                        }), color = MaterialTheme.colorScheme.secondary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                row.offered.forEach { Cover(it); Text(it) }
                            }
                            RepeatIcon(Modifier.size(20.dp), MaterialTheme.colorScheme.secondary)
                            Column(Modifier.weight(1f)) {
                                row.requested.forEach { Cover(it); Text(it) }
                            }
                        }
                        if (row.status == "Accepted") row.dueDate?.let {
                            val remaining = Instant.parse(it) - Clock.System.now()
                            Text(if (remaining.isNegative()) stringResource(Res.string.overdue)
                                else stringResource(Res.string.remaining, kotlin.math.ceil(remaining.inWholeSeconds / 86400.0).toInt()))
                        }
                        if (row.canAccept) Button(onClick = { vm.accept(row.id) }, enabled = !state.busy) {
                            Text(stringResource(Res.string.accept))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RowScope.TabItem(title: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.weight(1f).clickable { onClick() }.padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, fontWeight = FontWeight.Bold, color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(if (selected) MaterialTheme.colorScheme.secondary else Color.Transparent))
    }
}

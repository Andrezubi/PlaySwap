package ucb.playswap.feature.home.presentation.screen

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import ucb.playswap.feature.notification.domain.NotificationRepository
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.stringResource
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeViewModel
import ucb.playswap.feature.exchange.presentation.component.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.*

@Composable
fun HomeFeedScreen(
    onNavigateToNotifications: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToMyGames: () -> Unit,
    onNavigateToExchanges: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToChats: () -> Unit = {}
) {
    val vm = koinViewModel<ExchangeViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.catalog("", includeName = true) }
    val notifications = koinInject<NotificationRepository>()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var hasUnread by remember { mutableStateOf(false) }
    LaunchedEffect(notifications, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                try {
                    hasUnread = notifications.unreadCount() > 0
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    // Retain the last known count until the API is reachable again.
                }
                delay(15_000)
            }
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(Res.drawable.mateo_avatar),
                            contentDescription = null,
                            modifier = Modifier.size(44.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(stringResource(Res.string.greeting), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(state.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                    val notificationsLabel = stringResource(if (hasUnread) Res.string.inbox_unread else Res.string.inbox_title)
                    IconButton(
                        onClick = onNavigateToNotifications,
                        modifier = Modifier.testTag("home.inbox").size(40.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .semantics { contentDescription = notificationsLabel }
                    ) {
                        Box {
                            BellIcon(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onBackground)
                            if (hasUnread) {
                                Box(Modifier.align(Alignment.TopEnd).size(7.dp)
                                    .background(MaterialTheme.colorScheme.error, CircleShape)
                                    .testTag("home.inbox.unread"))
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            PlaySwapBottomNav(
                currentTab = 0,
                onTabSelected = { tab ->
                    when (tab) {
                        1 -> onNavigateToSearch()
                        2 -> onNavigateToMyGames()
                        3 -> onNavigateToExchanges()
                        4 -> onNavigateToProfile()

                        5 -> onNavigateToChats()
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(stringResource(Res.string.catalog), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Spacer(modifier = Modifier.height(4.dp))
                Text(stringResource(Res.string.catalog_sub), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))
            }
            item {
                LoadStatus(state) { vm.catalog("", includeName = true) }
                if (!state.busy && state.error == null && state.copies.isEmpty()) Text(stringResource(Res.string.empty_copies))
            }
            items(state.copies, key = { it.id }) { copy ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onNavigateToDetail(copy.id.toString()) },
                    shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp,
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PersonIcon(Modifier.size(40.dp), MaterialTheme.colorScheme.secondary)
                            Text(copy.ownerName, Modifier.padding(start = 10.dp), fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(stringResource(Res.string.available), fontSize = 11.sp)
                        Cover(copy.title, Modifier.width(76.dp).height(100.dp))
                        Text(copy.title, fontWeight = FontWeight.Bold)
                        Text(copy.console, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogCard(copy: ucb.playswap.feature.exchange.domain.model.Copy, open: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = open), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Cover(copy.title, Modifier.size(60.dp))
            Column(Modifier.padding(start = 14.dp)) {
                Text(copy.title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(Res.string.owner, copy.ownerName), fontSize = 13.sp)
                Text(copy.console, color = MaterialTheme.colorScheme.secondary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun PlaySwapBottomNav(
    currentTab: Int,
    onTabSelected: (Int) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 8.dp
    ) {
        val items = listOf(0 to Res.string.bottom_home, 1 to Res.string.bottom_search,
            2 to Res.string.bottom_games, 3 to Res.string.bottom_exchanges,
            5 to Res.string.bottom_chats, 4 to Res.string.bottom_profile)

        items.forEach { (index, item) ->
            NavigationBarItem(
                modifier = Modifier.testTag("nav.$index"),
                selected = currentTab == index,
                onClick = { onTabSelected(index) },
                icon = {
                    val iconColor = if (currentTab == index) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    when (index) {
                        0 -> HomeIcon(modifier = Modifier.size(22.dp), color = iconColor)
                        1 -> SearchIcon(modifier = Modifier.size(22.dp), color = iconColor)
                        2 -> BookIcon(modifier = Modifier.size(22.dp), color = iconColor)
                        3 -> RepeatIcon(modifier = Modifier.size(22.dp), color = iconColor)
                        5 -> ChatIcon(modifier = Modifier.size(22.dp), color = iconColor)
                        else -> PersonIcon(modifier = Modifier.size(22.dp), color = iconColor)
                    }
                },
                label = {
                    androidx.compose.foundation.text.BasicText(
                        stringResource(item), maxLines = 1, softWrap = false,
                        style = LocalTextStyle.current.copy(color = LocalContentColor.current),
                        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
                            minFontSize = 8.sp, maxFontSize = 11.sp, stepSize = 0.5.sp)
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = Color.Transparent
                )
            )
        }
    }
}

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToMyGames: () -> Unit,
    onNavigateToExchanges: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToChats: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    val vm = koinViewModel<ExchangeViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.refreshParameters() }
    val consoles = mapOf("PS5" to "PlayStation 5", "PS4" to "PlayStation 4", "Xbox" to "Xbox Series X", "Switch" to "Nintendo Switch")
    val filters = consoles.keys + state.parameters.distanceOptions.map { km ->
        val number = if (km == km.toInt().toDouble()) km.toInt().toString() else km.toString()
        stringResource(Res.string.distance_km, number)
    }
    var selectedFilter by remember { mutableStateOf<String?>(null) }
    androidx.lifecycle.compose.LifecycleResumeEffect(query, selectedFilter) {
        vm.catalog(query, console = consoles[selectedFilter])
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).statusBarsPadding().padding(top = 16.dp, start = 20.dp, end = 20.dp, bottom = 12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(Res.string.search_hint), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filters.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter.takeUnless { it == selectedFilter } },
                            enabled = filter in consoles,
                            label = { Text(filter) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = Color.Black,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = MaterialTheme.colorScheme.onBackground
                            )
                        )
                    }
                }
            }
        },
        bottomBar = {
            PlaySwapBottomNav(
                currentTab = 1,
                onTabSelected = { tab ->
                    when (tab) {
                        0 -> onNavigateToHome()
                        2 -> onNavigateToMyGames()
                        3 -> onNavigateToExchanges()
                        4 -> onNavigateToProfile()

                        5 -> onNavigateToChats()
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(stringResource(Res.string.results), fontSize = 11.sp)
                LoadStatus(state) { vm.catalog(query, console = consoles[selectedFilter]) }
                if (!state.busy && state.error == null && state.copies.isEmpty()) Text(stringResource(Res.string.empty_copies))
            }
            items(state.copies, key = { it.id }) { copy -> CatalogCard(copy) { onNavigateToDetail(copy.id.toString()) } }
        }
    }
}

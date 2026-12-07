package ucb.playswap.feature.home.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import edu.ucb.ds.components.cards.PrimaryCard
import edu.ucb.ds.components.lists.PrimaryChip
import edu.ucb.ds.components.textfields.PrimaryTextField
import edu.ucb.ds.icons.BellIcon
import edu.ucb.ds.icons.BookIcon
import edu.ucb.ds.icons.ChatIcon
import edu.ucb.ds.icons.HomeIcon
import edu.ucb.ds.icons.PersonIcon
import edu.ucb.ds.icons.RepeatIcon
import edu.ucb.ds.icons.SearchIcon
import edu.ucb.ds.theme.PlaySwapDsTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import playswap.shared.generated.resources.*
import ucb.playswap.feature.exchange.domain.model.Copy
import ucb.playswap.feature.exchange.presentation.component.Cover
import ucb.playswap.feature.exchange.presentation.component.LoadStatus
import ucb.playswap.feature.home.presentation.viewmodel.HomeEffect
import ucb.playswap.feature.home.presentation.viewmodel.HomeEvent
import ucb.playswap.feature.home.presentation.viewmodel.HomeViewModel
import ucb.playswap.feature.home.presentation.viewmodel.SearchEffect
import ucb.playswap.feature.home.presentation.viewmodel.SearchEvent
import ucb.playswap.feature.home.presentation.viewmodel.SearchViewModel
import ucb.playswap.navigation.mainTabSwipe

@Composable
fun HomeFeedScreen(
    onNavigateToNotifications: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    vm: HomeViewModel = koinViewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val colors = PlaySwapDsTheme.colors
    val typography = PlaySwapDsTheme.typography
    val spacing = PlaySwapDsTheme.spacing
    val shapes = PlaySwapDsTheme.shapes

    LifecycleResumeEffect(vm) {
        vm.onEvent(HomeEvent.OnLoad)
        onPauseOrDispose { }
    }
    LaunchedEffect(vm, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            vm.pollUnreadNotifications()
        }
    }
    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                HomeEffect.NavigateToNotifications -> onNavigateToNotifications()
                is HomeEffect.NavigateToDetail -> onNavigateToDetail(effect.gameId)
            }
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = colors.background,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = spacing.screen, vertical = 14.dp),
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
                        Spacer(modifier = Modifier.width(spacing.cardInner))
                        Column {
                            Text(
                                stringResource(Res.string.greeting),
                                style = typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            Text(
                                state.name,
                                style = typography.titleSmall,
                                color = colors.onBackground
                            )
                        }
                    }
                    val notificationsLabel = stringResource(
                        if (state.hasUnread) Res.string.inbox_unread else Res.string.inbox_title
                    )
                    IconButton(
                        onClick = { vm.onEvent(HomeEvent.OnOpenNotifications) },
                        modifier = Modifier
                            .testTag("home.inbox")
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant)
                            .semantics { contentDescription = notificationsLabel }
                    ) {
                        Box {
                            BellIcon(modifier = Modifier.size(20.dp), color = colors.onBackground)
                            if (state.hasUnread) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .size(7.dp)
                                        .background(colors.error, CircleShape)
                                        .testTag("home.inbox.unread")
                                )
                            }
                        }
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
            verticalArrangement = Arrangement.spacedBy(spacing.large),
            contentPadding = PaddingValues(bottom = spacing.xLarge)
        ) {
            item {
                Spacer(modifier = Modifier.height(spacing.medium))
                Text(
                    stringResource(Res.string.catalog),
                    style = typography.headingMedium,
                    color = colors.onBackground
                )
                Spacer(modifier = Modifier.height(spacing.small))
                Text(
                    stringResource(Res.string.catalog_sub),
                    style = typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(spacing.medium))
            }
            item {
                LoadStatus(state.busy, state.error) { vm.onEvent(HomeEvent.OnRetry) }
                if (!state.busy && state.error == null && state.copies.isEmpty()) {
                    Text(stringResource(Res.string.empty_matches), color = colors.onSurfaceVariant)
                }
            }
            items(state.copies, key = { it.id }) { copy ->
                PrimaryCard(
                    modifier = Modifier.clickable { vm.onEvent(HomeEvent.OnSelectCopy(copy.id)) },
                    shape = shapes.cardLarge,
                    border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.5f))
                ) {
                    Column(Modifier.padding(spacing.large)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PersonIcon(Modifier.size(40.dp), colors.secondary)
                            Text(
                                copy.ownerName,
                                Modifier.weight(1f).padding(start = 10.dp),
                                fontWeight = FontWeight.Bold
                            )
                            copy.matchType?.let { type ->
                                val isTotal = type == "Total"
                                val accent = if (isTotal) colors.secondary else colors.primary
                                Surface(shape = shapes.small, color = accent.copy(alpha = 0.15f)) {
                                    Text(
                                        stringResource(if (isTotal) Res.string.match_total else Res.string.match_partial),
                                        Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(stringResource(Res.string.available), fontSize = 11.sp)
                        Cover(copy.title, Modifier.width(76.dp).height(100.dp))
                        Text(copy.title, fontWeight = FontWeight.Bold)
                        Text(copy.console, fontSize = 11.sp, color = colors.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogCard(copy: Copy, open: () -> Unit) {
    val colors = PlaySwapDsTheme.colors
    val spacing = PlaySwapDsTheme.spacing
    PrimaryCard(
        modifier = Modifier.clickable(onClick = open),
        shape = PlaySwapDsTheme.shapes.card,
        containerColor = colors.surface
    ) {
        Row(Modifier.padding(spacing.large), verticalAlignment = Alignment.CenterVertically) {
            Cover(copy.title, Modifier.size(60.dp))
            Column(Modifier.padding(start = 14.dp)) {
                Text(copy.title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(Res.string.owner, copy.ownerName), style = PlaySwapDsTheme.typography.bodySmall)
                Text(copy.console, color = colors.secondary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun PlaySwapBottomNav(
    currentTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val colors = PlaySwapDsTheme.colors
    NavigationBar(
        containerColor = colors.background,
        tonalElevation = 8.dp
    ) {
        val items = listOf(
            0 to Res.string.bottom_home,
            1 to Res.string.bottom_search,
            2 to Res.string.bottom_games,
            3 to Res.string.bottom_exchanges,
            5 to Res.string.bottom_chats,
            4 to Res.string.bottom_profile
        )

        items.forEach { (index, item) ->
            NavigationBarItem(
                modifier = Modifier.testTag("nav.$index"),
                selected = currentTab == index,
                onClick = { onTabSelected(index) },
                icon = {
                    val iconColor = if (currentTab == index) colors.secondary else colors.onSurfaceVariant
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
                    BasicText(
                        stringResource(item),
                        maxLines = 1,
                        softWrap = false,
                        style = LocalTextStyle.current.copy(color = LocalContentColor.current),
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 8.sp,
                            maxFontSize = 11.sp,
                            stepSize = 0.5.sp
                        )
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.secondary,
                    selectedTextColor = colors.secondary,
                    unselectedIconColor = colors.onSurfaceVariant,
                    unselectedTextColor = colors.onSurfaceVariant,
                    indicatorColor = colors.secondary.copy(alpha = 0.13f)
                )
            )
        }
    }
}

@Composable
fun SearchScreen(
    onNavigateToDetail: (String) -> Unit,
    vm: SearchViewModel = koinViewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val colors = PlaySwapDsTheme.colors
    val spacing = PlaySwapDsTheme.spacing
    val shapes = PlaySwapDsTheme.shapes

    LaunchedEffect(vm) { vm.onEvent(SearchEvent.OnLoadParameters) }
    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                is SearchEffect.NavigateToDetail -> onNavigateToDetail(effect.gameId)
            }
        }
    }

    val filters = state.consoles.keys + state.parameters.distanceOptions.map { km ->
        val number = if (km == km.toInt().toDouble()) km.toInt().toString() else km.toString()
        stringResource(Res.string.distance_km, number)
    }

    LifecycleResumeEffect(vm) {
        vm.onEvent(SearchEvent.OnResume)
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .statusBarsPadding()
                    .padding(top = spacing.large, start = spacing.screen, end = spacing.screen, bottom = spacing.cardInner)
            ) {
                PrimaryTextField(
                    value = state.query,
                    onValueChange = { vm.onEvent(SearchEvent.OnQueryChanged(it)) },
                    placeholder = { Text(stringResource(Res.string.search_hint), color = colors.onSurfaceVariant) },
                    shape = shapes.pillMedium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.outlineVariant,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface
                    )
                )
                Spacer(modifier = Modifier.height(spacing.cardInner))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(spacing.medium)
                ) {
                    filters.forEach { filter ->
                        PrimaryChip(
                            label = filter,
                            selected = state.selectedFilter == filter,
                            onClick = { vm.onEvent(SearchEvent.OnFilterToggled(filter)) },
                            enabled = filter in state.consoles,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.secondary,
                                selectedLabelColor = Color.Black,
                                containerColor = colors.surfaceVariant,
                                labelColor = colors.onBackground
                            )
                        )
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
                .padding(spacing.screen),
            verticalArrangement = Arrangement.spacedBy(spacing.cardInner)
        ) {
            item {
                Text(stringResource(Res.string.results), fontSize = 11.sp)
                LoadStatus(state.busy, state.error) { vm.onEvent(SearchEvent.OnRetry) }
                if (!state.busy && state.error == null && state.copies.isEmpty()) {
                    Text(stringResource(Res.string.empty_copies))
                }
            }
            items(state.copies, key = { it.id }) { copy ->
                CatalogCard(copy) { vm.onEvent(SearchEvent.OnSelectCopy(copy.id)) }
            }
        }
    }
}

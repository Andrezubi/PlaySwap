package ucb.playswap.feature.game.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.ucb.ds.components.buttons.PrimaryButton
import edu.ucb.ds.components.buttons.PrimaryOutlinedButton
import edu.ucb.ds.components.cards.PrimaryCard
import edu.ucb.ds.components.lists.PrimaryChip
import edu.ucb.ds.components.lists.PrimaryUnderlineTab
import edu.ucb.ds.components.surfaces.PrimaryTopBar
import edu.ucb.ds.components.textfields.PrimaryTextField
import edu.ucb.ds.icons.AddIcon
import edu.ucb.ds.icons.CloseIcon
import edu.ucb.ds.icons.MoreVertIcon
import edu.ucb.ds.icons.PersonIcon
import edu.ucb.ds.icons.SearchIcon
import edu.ucb.ds.theme.PlaySwapDsTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import playswap.shared.generated.resources.*
import ucb.playswap.core.network.Failure
import ucb.playswap.core.theme.FailureText
import ucb.playswap.core.theme.textRes
import ucb.playswap.feature.exchange.presentation.component.Cover
import ucb.playswap.feature.exchange.presentation.component.LoadStatus
import ucb.playswap.feature.exchange.presentation.viewmodel.MatchDetailEffect
import ucb.playswap.feature.exchange.presentation.viewmodel.MatchDetailEvent
import ucb.playswap.feature.exchange.presentation.viewmodel.MatchDetailViewModel
import ucb.playswap.feature.game.domain.model.AddGameTarget
import ucb.playswap.feature.game.domain.model.GameCondition
import ucb.playswap.feature.game.presentation.component.CatalogGameRow
import ucb.playswap.feature.game.presentation.component.GameLibraryCard
import ucb.playswap.feature.game.presentation.component.conditionLabel
import ucb.playswap.feature.game.presentation.state.AddGameEffect
import ucb.playswap.feature.game.presentation.state.AddGameEvent
import ucb.playswap.feature.game.presentation.state.MyGamesEffect
import ucb.playswap.feature.game.presentation.state.MyGamesEvent
import ucb.playswap.feature.game.presentation.viewmodel.AddGameViewModel
import ucb.playswap.feature.game.presentation.viewmodel.MyGamesViewModel
import ucb.playswap.navigation.mainTabSwipe

@Composable
fun MatchDetailScreen(
    gameId: String,
    onBack: () -> Unit,
    onRequestSwap: (Long?, Long?) -> Unit,
    onNavigateChat: (Long) -> Unit,
    vm: MatchDetailViewModel = koinViewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val colors = PlaySwapDsTheme.colors
    val spacing = PlaySwapDsTheme.spacing
    val shapes = PlaySwapDsTheme.shapes
    var openedWishlist by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    var openedCopiesMine by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(gameId) { vm.onEvent(MatchDetailEvent.OnLoad(gameId.toLong())) }
    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                MatchDetailEffect.NavigateBack -> onBack()
                is MatchDetailEffect.NavigateToRequestSwap -> onRequestSwap(effect.offeredId, effect.requestedId)
                is MatchDetailEffect.NavigateToChat -> onNavigateChat(effect.peerId)
            }
        }
    }

    openedWishlist?.let { (title, games) ->
        AlertDialog(
            onDismissRequest = { openedWishlist = null },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = {
                if (games.isEmpty()) {
                    Text(stringResource(Res.string.empty_wishlist), color = colors.onSurfaceVariant)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(games) { gameTitle ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Cover(gameTitle, Modifier.size(40.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(gameTitle, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { openedWishlist = null }) {
                    Text(stringResource(Res.string.close))
                }
            }
        )
    }

    openedCopiesMine?.let { isMine ->
        val copies = if (isMine) state.copies else state.theirCopies
        val selectedId = if (isMine) state.offered.firstOrNull() else state.requested.firstOrNull()
        val dialogTitle = if (isMine) {
            stringResource(Res.string.yours)
        } else {
            stringResource(Res.string.theirs, state.target?.ownerName.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { openedCopiesMine = null },
            title = { Text(dialogTitle, fontWeight = FontWeight.Bold) },
            text = {
                if (copies.isEmpty()) {
                    Text(stringResource(Res.string.empty_copies), color = colors.onSurfaceVariant)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(copies, key = { it.id }) { copy ->
                            val selected = copy.id == selectedId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shapes.small)
                                    .clickable {
                                        vm.onEvent(
                                            if (isMine) MatchDetailEvent.OnSelectOffered(copy.id)
                                            else MatchDetailEvent.OnSelectRequested(copy.id)
                                        )
                                        openedCopiesMine = null
                                    }
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = {
                                        vm.onEvent(
                                            if (isMine) MatchDetailEvent.OnSelectOffered(copy.id)
                                            else MatchDetailEvent.OnSelectRequested(copy.id)
                                        )
                                        openedCopiesMine = null
                                    }
                                )
                                Cover(copy.title, Modifier.size(40.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(copy.title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Text(copy.console, fontSize = 11.sp, color = colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { openedCopiesMine = null }) {
                    Text(stringResource(Res.string.close))
                }
            }
        )
    }
    Scaffold(
        topBar = {
            PrimaryTopBar(
                title = stringResource(Res.string.detail),
                onBack = { vm.onEvent(MatchDetailEvent.OnBack) },
                actions = {
                    IconButton(onClick = {}) {
                        MoreVertIcon(modifier = Modifier.size(20.dp), color = colors.onBackground)
                    }
                }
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
            LoadStatus(state.busy, state.error) { vm.onEvent(MatchDetailEvent.OnLoad(gameId.toLong())) }
            state.target?.let { target ->
                PrimaryCard {
                    Row(Modifier.fillMaxWidth().padding(spacing.large), verticalAlignment = Alignment.CenterVertically) {
                        PersonIcon(Modifier.size(40.dp), colors.secondary)
                        Text(
                            target.ownerName,
                            Modifier.weight(1f).padding(start = spacing.cardInner),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("${state.comparison?.compatibility ?: 0}%", color = colors.secondary)
                    }
                }
                Spacer(Modifier.height(spacing.xLarge))
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.large)) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(Res.string.yours), color = colors.secondary)
                        if (state.copies.isEmpty()) Text(stringResource(Res.string.empty_copies))
                        val previewCopy = state.copies.firstOrNull { it.id in state.offered } ?: state.copies.firstOrNull()
                        previewCopy?.let {
                            PrimaryCard(
                                modifier = Modifier.fillMaxWidth().clickable { openedCopiesMine = true },
                                shape = shapes.input
                            ) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Cover(it.title)
                                    Spacer(Modifier.width(spacing.medium))
                                    Column {
                                        Text(it.title, style = PlaySwapDsTheme.typography.label)
                                        Text(it.console, fontSize = 10.sp, color = colors.onSurfaceVariant)
                                        if (state.copies.size > 1) {
                                            Text(
                                                stringResource(Res.string.wishlist_more, state.copies.size - 1),
                                                fontSize = 11.sp,
                                                color = colors.secondary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(Res.string.theirs, target.ownerName))
                        val theirPreview = state.theirCopies.firstOrNull { it.id in state.requested } ?: target
                        PrimaryCard(
                            modifier = Modifier.fillMaxWidth().clickable { openedCopiesMine = false },
                            shape = shapes.input
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Cover(theirPreview.title)
                                Spacer(Modifier.width(spacing.medium))
                                Column {
                                    Text(theirPreview.title, style = PlaySwapDsTheme.typography.label)
                                    Text(theirPreview.console, fontSize = 10.sp, color = colors.onSurfaceVariant)
                                    if (state.theirCopies.size > 1) {
                                        Text(
                                            stringResource(Res.string.wishlist_more, state.theirCopies.size - 1),
                                            fontSize = 11.sp,
                                            color = colors.primary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(spacing.large))
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.large)) {
                    listOf(
                        stringResource(Res.string.wishlist_self) to state.comparison?.ownWishlist.orEmpty(),
                        stringResource(Res.string.wishlist_peer, target.ownerName) to state.comparison?.theirWishlist.orEmpty()
                    ).forEach { (label, titles) ->
                        Column(Modifier.weight(1f)) {
                            Text(label, fontSize = 11.sp, color = colors.primary)
                            PrimaryCard(
                                modifier = Modifier.fillMaxWidth().clickable { openedWishlist = label to titles },
                                shape = shapes.input
                            ) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    titles.firstOrNull()?.let { Cover(it); Spacer(Modifier.width(spacing.medium)) }
                                    Column {
                                        Text(
                                            titles.firstOrNull() ?: stringResource(Res.string.empty_wishlist),
                                            style = PlaySwapDsTheme.typography.label
                                        )
                                        if (titles.size > 1) {
                                            Text(
                                                stringResource(Res.string.wishlist_more, titles.size - 1),
                                                fontSize = 11.sp,
                                                color = colors.secondary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1f))

            PrimaryButton(
                label = stringResource(Res.string.request),
                onClick = { vm.onEvent(MatchDetailEvent.OnRequestSwap) },
                enabled = state.target != null && !state.busy && state.offered.isNotEmpty() && state.requested.isNotEmpty()
            )
            Spacer(modifier = Modifier.height(spacing.cardInner))
            PrimaryOutlinedButton(
                label = stringResource(Res.string.chat),
                onClick = { vm.onEvent(MatchDetailEvent.OnNavigateChat) },
                enabled = state.target != null && !state.busy
            )
        }
    }
}

@Composable
fun MyGamesScreen(
    vm: MyGamesViewModel = koinViewModel(),
    onAddNewGame: (String) -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeEffectError by remember { mutableStateOf<Failure?>(null) }
    val colors = PlaySwapDsTheme.colors
    val typography = PlaySwapDsTheme.typography
    val spacing = PlaySwapDsTheme.spacing

    LaunchedEffect(vm) { vm.onEvent(MyGamesEvent.OnLoad) }
    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                is MyGamesEffect.ShowError -> activeEffectError = effect.failure
                is MyGamesEffect.NavigateToAddGame -> onAddNewGame(effect.target)
            }
        }
    }
    activeEffectError?.let { failure ->
        val message = stringResource(failure.textRes())
        LaunchedEffect(failure) {
            snackbarHostState.showSnackbar(message)
            activeEffectError = null
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .statusBarsPadding()
                    .padding(horizontal = spacing.screen, vertical = spacing.large)
            ) {
                Text(
                    text = stringResource(Res.string.my_games_title),
                    style = typography.heading,
                    color = colors.onBackground
                )
                Text(
                    text = stringResource(Res.string.my_games_subtitle),
                    style = typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(spacing.large))
                Row(modifier = Modifier.fillMaxWidth()) {
                    TabItem(
                        title = stringResource(Res.string.tab_owned, state.ownedCopies.size),
                        selected = state.selectedTab == 0,
                        modifier = Modifier.testTag("mygames.tab.owned")
                    ) { vm.onEvent(MyGamesEvent.OnSelectTab(0)) }
                    TabItem(
                        title = stringResource(Res.string.tab_wishlist, state.wishlist.size),
                        selected = state.selectedTab == 1,
                        modifier = Modifier.testTag("mygames.tab.wishlist")
                    ) { vm.onEvent(MyGamesEvent.OnSelectTab(1)) }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { vm.onEvent(MyGamesEvent.OnAddNewGame) },
                modifier = Modifier.testTag("mygames.fab.add"),
                containerColor = colors.secondary,
                contentColor = colors.onSecondary,
                shape = CircleShape
            ) {
                AddIcon(modifier = Modifier.size(24.dp), color = colors.onSecondary)
            }
        },
        containerColor = colors.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .mainTabSwipe()
                .padding(horizontal = spacing.screen)
        ) {
            if (state.busy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            state.error?.let { failure ->
                Spacer(modifier = Modifier.height(spacing.medium))
                FailureText(failure)
                TextButton(onClick = { vm.onEvent(MyGamesEvent.OnRetry) }) {
                    Text(stringResource(Res.string.retry))
                }
            }

            if (state.selectedTab == 0) {
                if (!state.busy && state.error == null && state.ownedCopies.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.empty_owned),
                            color = colors.onSurfaceVariant
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.large),
                        verticalArrangement = Arrangement.spacedBy(spacing.large),
                        contentPadding = PaddingValues(vertical = spacing.large)
                    ) {
                        items(state.ownedCopies, key = { it.id }) { copy ->
                            GameLibraryCard(
                                title = copy.title,
                                pictureKey = copy.picture,
                                badgeText = copy.console,
                                secondaryBadgeText = if (copy.isReserved) {
                                    stringResource(Res.string.status_reserved)
                                } else {
                                    conditionLabel(copy.condition)
                                },
                                removing = state.removingCopyId == copy.id,
                                canRemove = !copy.isReserved,
                                onRemove = { vm.onEvent(MyGamesEvent.OnRemoveCopy(copy.id)) }
                            )
                        }
                    }
                }
            } else {
                if (!state.busy && state.error == null && state.wishlist.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.empty_wishlist_tab),
                            color = colors.onSurfaceVariant
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.large),
                        verticalArrangement = Arrangement.spacedBy(spacing.large),
                        contentPadding = PaddingValues(vertical = spacing.large)
                    ) {
                        items(state.wishlist, key = { it.id }) { item ->
                            GameLibraryCard(
                                title = item.title,
                                pictureKey = item.picture,
                                badgeText = item.consoles.firstOrNull().orEmpty(),
                                secondaryBadgeText = if (item.consoles.size > 1) "+${item.consoles.size - 1}" else null,
                                removing = state.removingWishlistGameId == item.gameId,
                                canRemove = true,
                                onRemove = { vm.onEvent(MyGamesEvent.OnRemoveFromWishlist(item.gameId)) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddGameScreen(
    target: String,
    onBack: () -> Unit,
    onGameAdded: () -> Unit,
    vm: AddGameViewModel = koinViewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val parsedTarget = remember(target) { AddGameTarget.fromRoute(target) }
    val snackbarHostState = remember { SnackbarHostState() }
    var activeEffectError by remember { mutableStateOf<Failure?>(null) }
    val colors = PlaySwapDsTheme.colors
    val spacing = PlaySwapDsTheme.spacing
    val shapes = PlaySwapDsTheme.shapes

    LaunchedEffect(parsedTarget) { vm.onEvent(AddGameEvent.OnLoad(parsedTarget)) }
    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                AddGameEffect.AddedAndBack -> onGameAdded()
                is AddGameEffect.ShowError -> activeEffectError = effect.failure
            }
        }
    }
    activeEffectError?.let { failure ->
        val message = stringResource(failure.textRes())
        LaunchedEffect(failure) {
            snackbarHostState.showSnackbar(message)
            activeEffectError = null
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            PrimaryTopBar(
                title = stringResource(
                    if (parsedTarget == AddGameTarget.OWNED) Res.string.add_to_owned
                    else Res.string.add_to_wishlist
                ),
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
                .padding(horizontal = spacing.screen)
        ) {
            PrimaryTextField(
                value = state.searchQuery,
                onValueChange = { vm.onEvent(AddGameEvent.OnSearchQueryChange(it)) },
                modifier = Modifier.testTag("addgame.search"),
                placeholder = { Text(stringResource(Res.string.search_hint)) },
                leadingIcon = {
                    SearchIcon(
                        modifier = Modifier.size(20.dp),
                        color = colors.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { vm.onEvent(AddGameEvent.OnSearchQueryChange("")) }) {
                            CloseIcon(
                                modifier = Modifier.size(18.dp),
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                shape = shapes.inputAlt
            )

            Spacer(modifier = Modifier.height(spacing.cardInner))

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing.medium)
            ) {
                PrimaryChip(
                    label = stringResource(Res.string.all_consoles),
                    selected = state.selectedConsoleId == null,
                    onClick = { vm.onEvent(AddGameEvent.OnConsoleFilterChange(null)) }
                )
                state.consoles.forEach { console ->
                    PrimaryChip(
                        label = console.name,
                        selected = state.selectedConsoleId == console.id,
                        onClick = { vm.onEvent(AddGameEvent.OnConsoleFilterChange(console.id)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.medium))

            if (state.busy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            state.error?.let { failure ->
                Spacer(modifier = Modifier.height(spacing.medium))
                FailureText(failure)
                TextButton(onClick = { vm.onEvent(AddGameEvent.OnLoad(parsedTarget)) }) {
                    Text(stringResource(Res.string.retry))
                }
            }

            if (!state.busy && state.error == null && state.sections.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(Res.string.no_catalog_games),
                        color = colors.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(spacing.cardInner),
                    contentPadding = PaddingValues(vertical = spacing.cardInner)
                ) {
                    state.sections.forEach { section ->
                        item(key = "header_${section.console.id}") {
                            Text(
                                text = section.console.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.secondary,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(
                            items = section.games,
                            key = { game -> "c_${section.console.id}_g_${game.id}" }
                        ) { game ->
                            val alreadyAdded = if (parsedTarget == AddGameTarget.WISHLIST) {
                                game.id in state.wishlistedGameIds
                            } else {
                                (game.id to section.console.id) in state.ownedGameConsolePairs
                            }
                            CatalogGameRow(
                                game = game,
                                alreadyAdded = alreadyAdded,
                                submitting = state.submitting,
                                onAddClick = {
                                    if (parsedTarget == AddGameTarget.WISHLIST) {
                                        vm.onEvent(AddGameEvent.OnAddToWishlist(game.id))
                                    } else {
                                        val ref = game.consoles.firstOrNull { it.id == section.console.id }
                                            ?: return@CatalogGameRow
                                        vm.onEvent(AddGameEvent.OnStartAddOwned(game, ref))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    state.pendingCopyDialog?.let { dialog ->
        AlertDialog(
            onDismissRequest = { vm.onEvent(AddGameEvent.OnDismissOwnedDialog) },
            title = { Text(dialog.game.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.cardInner)) {
                    Text(
                        text = dialog.console.name,
                        style = PlaySwapDsTheme.typography.bodySmall,
                        color = colors.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(Res.string.condition_label),
                        style = PlaySwapDsTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(spacing.medium)
                    ) {
                        GameCondition.entries.forEach { cond ->
                            PrimaryChip(
                                label = conditionLabel(cond),
                                selected = dialog.condition == cond,
                                onClick = { vm.onEvent(AddGameEvent.OnConditionSelected(cond)) }
                            )
                        }
                    }
                    PrimaryTextField(
                        value = dialog.editionName,
                        onValueChange = { vm.onEvent(AddGameEvent.OnEditionNameChanged(it)) },
                        label = { Text(stringResource(Res.string.edition_label)) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { vm.onEvent(AddGameEvent.OnConfirmAddOwned) },
                    enabled = !state.submitting
                ) {
                    Text(stringResource(Res.string.done))
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.onEvent(AddGameEvent.OnDismissOwnedDialog) }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }
}

@Composable
fun RowScope.TabItem(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    PrimaryUnderlineTab(
        title = title,
        selected = selected,
        modifier = modifier,
        onClick = onClick
    )
}

package ucb.playswap.feature.game.presentation.screen

import ucb.playswap.navigation.mainTabSwipe
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.stringResource
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeViewModel
import ucb.playswap.feature.exchange.presentation.component.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import playswap.shared.generated.resources.*
import ucb.playswap.core.network.Failure
import ucb.playswap.core.theme.*
import ucb.playswap.feature.game.domain.model.AddGameTarget
import ucb.playswap.feature.game.domain.model.GameCondition
import ucb.playswap.feature.game.presentation.component.CatalogGameRow
import ucb.playswap.feature.game.presentation.component.GameLibraryCard
import ucb.playswap.feature.game.presentation.component.conditionLabel
import ucb.playswap.feature.game.presentation.state.AddGameEffect
import ucb.playswap.feature.game.presentation.state.MyGamesEffect
import ucb.playswap.feature.game.presentation.viewmodel.AddGameViewModel
import ucb.playswap.feature.game.presentation.viewmodel.MyGamesViewModel

@Composable
fun MatchDetailScreen(
    gameId: String,
    onBack: () -> Unit,
    onRequestSwap: (Long?, Long?) -> Unit,
    onNavigateChat: (Long) -> Unit
) {
    val vm = koinViewModel<ExchangeViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()
    var openedWishlist by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    var openedCopiesMine by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(gameId) { vm.loadForm(gameId.toLong()) }
    openedWishlist?.let { (title, games) ->
        AlertDialog(
            onDismissRequest = { openedWishlist = null },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = {
                if (games.isEmpty()) {
                    Text(stringResource(Res.string.empty_wishlist), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    Text(stringResource(Res.string.empty_copies), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (isMine) vm.select(copy.id) else vm.selectRequested(copy.id)
                                        openedCopiesMine = null
                                    }
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = {
                                        if (isMine) vm.select(copy.id) else vm.selectRequested(copy.id)
                                        openedCopiesMine = null
                                    }
                                )
                                Cover(copy.title, Modifier.size(40.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(copy.title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Text(copy.console, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            Box(modifier = Modifier.statusBarsPadding()) {
                TopAppBar(
                    title = { Text(stringResource(Res.string.detail), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            BackIcon(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onBackground)
                        }
                    },
                    actions = {
                        IconButton(onClick = {}) {
                            MoreVertIcon(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onBackground)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).navigationBarsPadding().padding(ScreenPadding)) {
            LoadStatus(state) { vm.loadForm(gameId.toLong()) }
            state.target?.let { target ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        PersonIcon(Modifier.size(40.dp), MaterialTheme.colorScheme.secondary)
                        Text(target.ownerName, Modifier.weight(1f).padding(start = 12.dp), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("${state.comparison?.compatibility ?: 0}%", color = MaterialTheme.colorScheme.secondary)
                    }
                }
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(Res.string.yours), color = MaterialTheme.colorScheme.secondary)
                        if (state.copies.isEmpty()) Text(stringResource(Res.string.empty_copies))
                        val previewCopy = state.copies.firstOrNull { it.id in state.offered } ?: state.copies.firstOrNull()
                        previewCopy?.let {
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { openedCopiesMine = true },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Cover(it.title)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(it.title, fontSize = 12.sp)
                                        Text(it.console, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (state.copies.size > 1) {
                                            Text(
                                                stringResource(Res.string.wishlist_more, state.copies.size - 1),
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.secondary,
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
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { openedCopiesMine = false },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Cover(theirPreview.title)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(theirPreview.title, fontSize = 12.sp)
                                    Text(theirPreview.console, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (state.theirCopies.size > 1) {
                                        Text(
                                            stringResource(Res.string.wishlist_more, state.theirCopies.size - 1),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    listOf(stringResource(Res.string.wishlist_self) to state.comparison?.ownWishlist.orEmpty(),
                        stringResource(Res.string.wishlist_peer, target.ownerName) to state.comparison?.theirWishlist.orEmpty())
                        .forEach { (label, titles) ->
                            Column(Modifier.weight(1f)) {
                                Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable { openedWishlist = label to titles },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        titles.firstOrNull()?.let { Cover(it); Spacer(Modifier.width(8.dp)) }
                                        Column {
                                            Text(titles.firstOrNull() ?: stringResource(Res.string.empty_wishlist), fontSize = 12.sp)
                                            if (titles.size > 1) {
                                                Text(
                                                    stringResource(Res.string.wishlist_more, titles.size - 1),
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.secondary,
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

            PlaySwapAction(
                stringResource(Res.string.request),
                { onRequestSwap(state.offered.firstOrNull(), state.requested.firstOrNull()) },
                enabled = state.target != null && !state.busy && state.offered.isNotEmpty() && state.requested.isNotEmpty()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = { state.target?.let { onNavigateChat(it.ownerId) } },
                enabled = state.target != null && !state.busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(26.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(stringResource(Res.string.chat), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            }
        }
    }
}

@Composable
fun MyGamesScreen(onAddNewGame: (String) -> Unit) {
    val vm = koinViewModel<MyGamesViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeEffectError by remember { mutableStateOf<Failure?>(null) }

    LaunchedEffect(vm) { vm.load() }
    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                is MyGamesEffect.ShowError -> activeEffectError = effect.failure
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
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .padding(horizontal = ScreenPadding, vertical = 16.dp)
            ) {
                Text(
                    text = stringResource(Res.string.my_games_title),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(Res.string.my_games_subtitle),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    TabItem(
                        title = stringResource(Res.string.tab_owned, state.ownedCopies.size),
                        selected = state.selectedTab == 0,
                        modifier = Modifier.testTag("mygames.tab.owned")
                    ) { vm.selectTab(0) }
                    TabItem(
                        title = stringResource(Res.string.tab_wishlist, state.wishlist.size),
                        selected = state.selectedTab == 1,
                        modifier = Modifier.testTag("mygames.tab.wishlist")
                    ) { vm.selectTab(1) }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onAddNewGame(if (state.selectedTab == 0) "owned" else "wishlist") },
                modifier = Modifier.testTag("mygames.fab.add"),
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                shape = CircleShape
            ) {
                AddIcon(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onSecondary)
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .mainTabSwipe()
                .padding(horizontal = ScreenPadding)
        ) {
            if (state.busy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            state.error?.let { failure ->
                Spacer(modifier = Modifier.height(8.dp))
                FailureText(failure)
                TextButton(onClick = vm::load) {
                    Text(stringResource(Res.string.retry))
                }
            }

            if (state.selectedTab == 0) {
                if (!state.busy && state.error == null && state.ownedCopies.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.empty_owned),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(vertical = 16.dp)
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
                                onRemove = { vm.removeCopy(copy.id) }
                            )
                        }
                    }
                }
            } else {
                if (!state.busy && state.error == null && state.wishlist.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.empty_wishlist_tab),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(vertical = 16.dp)
                    ) {
                        items(state.wishlist, key = { it.id }) { item ->
                            GameLibraryCard(
                                title = item.title,
                                pictureKey = item.picture,
                                badgeText = item.consoles.firstOrNull().orEmpty(),
                                secondaryBadgeText = if (item.consoles.size > 1) "+${item.consoles.size - 1}" else null,
                                removing = state.removingWishlistGameId == item.gameId,
                                canRemove = true,
                                onRemove = { vm.removeFromWishlist(item.gameId) }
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
    onGameAdded: () -> Unit
) {
    val vm = koinViewModel<AddGameViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()
    val parsedTarget = remember(target) { AddGameTarget.fromRoute(target) }
    val snackbarHostState = remember { SnackbarHostState() }
    var activeEffectError by remember { mutableStateOf<Failure?>(null) }

    LaunchedEffect(parsedTarget) { vm.load(parsedTarget) }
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
            Box(modifier = Modifier.statusBarsPadding()) {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(
                                if (parsedTarget == AddGameTarget.OWNED) Res.string.add_to_owned
                                else Res.string.add_to_wishlist
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            BackIcon(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .padding(horizontal = ScreenPadding)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = vm::onSearchQueryChange,
                modifier = Modifier.fillMaxWidth().testTag("addgame.search"),
                placeholder = { Text(stringResource(Res.string.search_hint)) },
                leadingIcon = {
                    SearchIcon(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { vm.onSearchQueryChange("") }) {
                            CloseIcon(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.selectedConsoleId == null,
                    onClick = { vm.onConsoleFilterChange(null) },
                    label = { Text(stringResource(Res.string.all_consoles)) }
                )
                state.consoles.forEach { console ->
                    FilterChip(
                        selected = state.selectedConsoleId == console.id,
                        onClick = { vm.onConsoleFilterChange(console.id) },
                        label = { Text(console.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (state.busy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            state.error?.let { failure ->
                Spacer(modifier = Modifier.height(8.dp))
                FailureText(failure)
                TextButton(onClick = { vm.load(parsedTarget) }) {
                    Text(stringResource(Res.string.retry))
                }
            }

            if (!state.busy && state.error == null && state.sections.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(Res.string.no_catalog_games),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    state.sections.forEach { section ->
                        item(key = "header_${section.console.id}") {
                            Text(
                                text = section.console.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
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
                                        vm.onAddToWishlist(game.id)
                                    } else {
                                        val ref = game.consoles.firstOrNull { it.id == section.console.id }
                                            ?: return@CatalogGameRow
                                        vm.onStartAddOwned(game, ref)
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
            onDismissRequest = vm::onDismissOwnedDialog,
            title = { Text(dialog.game.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = dialog.console.name,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(Res.string.condition_label),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GameCondition.entries.forEach { cond ->
                            FilterChip(
                                selected = dialog.condition == cond,
                                onClick = { vm.onConditionSelected(cond) },
                                label = { Text(conditionLabel(cond)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = dialog.editionName,
                        onValueChange = vm::onEditionNameChanged,
                        label = { Text(stringResource(Res.string.edition_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = vm::onConfirmAddOwned,
                    enabled = !state.submitting
                ) {
                    Text(stringResource(Res.string.done))
                }
            },
            dismissButton = {
                TextButton(onClick = vm::onDismissOwnedDialog) {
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
    Column(
        modifier = modifier.weight(1f).clickable { onClick() }.padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) MaterialTheme.colorScheme.secondary else Color.Transparent)
        )
    }
}

package ucb.playswap.feature.game.presentation.screen

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.stringResource
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeViewModel
import ucb.playswap.feature.exchange.presentation.component.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.*
import ucb.playswap.feature.home.presentation.screen.PlaySwapBottomNav

@Composable
fun MatchDetailScreen(
    gameId: String,
    onBack: () -> Unit,
    onRequestSwap: () -> Unit,
    onNavigateChat: () -> Unit
) {
    val vm = koinViewModel<ExchangeViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(gameId) { vm.loadForm(gameId.toLong()) }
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
        Column(modifier = Modifier.fillMaxSize().padding(padding).navigationBarsPadding().padding(20.dp)) {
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
                        state.copies.firstOrNull()?.let { Cover(it.title); Text(it.title) }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(Res.string.theirs, target.ownerName))
                        Cover(target.title)
                        Text(target.title)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    listOf(stringResource(Res.string.wishlist_self) to state.comparison?.ownWishlist.orEmpty(),
                        stringResource(Res.string.wishlist_peer, target.ownerName) to state.comparison?.theirWishlist.orEmpty())
                        .forEach { (label, titles) ->
                            Column(Modifier.weight(1f)) {
                                Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        titles.firstOrNull()?.let { Cover(it); Spacer(Modifier.width(8.dp)) }
                                        Text(titles.firstOrNull() ?: stringResource(Res.string.empty_wishlist), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                }
            }
            Spacer(modifier = Modifier.weight(1f))

            val gradientBrush = Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.primary))
            Button(
                onClick = onRequestSwap,
                enabled = state.target != null && !state.busy && state.copies.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(gradientBrush),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Text(stringResource(Res.string.request), fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onNavigateChat,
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
fun MyGamesScreen(
    onBack: () -> Unit,
    onAddNewGame: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToExchanges: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    val myGames = listOf(
        GameCardInfo("God of War Ragnarok", "PS5", Res.drawable.god_of_war),
        GameCardInfo("Cyberpunk 2077", "XBOX", Res.drawable.cyberpunk),
        GameCardInfo("Zelda: Tears of the Ki...", "SWITCH", Res.drawable.zelda_totk),
        GameCardInfo("Elden Ring", "PS5", Res.drawable.elden_ring)
    )

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(Color(0xFF0B0B0F)).statusBarsPadding().padding(20.dp)) {
                Text("Mis Juegos", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Gestiona tu biblioteca personal", fontSize = 13.sp, color = Color(0xFFA3A3C2))
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    TabItem("Tengo (4)", selectedTab == 0) { selectedTab = 0 }
                    TabItem("Busco (2)", selectedTab == 1) { selectedTab = 1 }
                }
            }
        },
        bottomBar = {
            PlaySwapBottomNav(
                currentTab = 2,
                onTabSelected = { tab ->
                    when (tab) {
                        0 -> onNavigateToHome()
                        1 -> onNavigateToSearch()
                        3 -> onNavigateToExchanges()
                        4 -> onNavigateToProfile()
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddNewGame,
                containerColor = Color(0xFF00D9A6),
                shape = CircleShape
            ) {
                AddIcon(modifier = Modifier.size(24.dp), color = Color.Black)
            }
        },
        containerColor = Color(0xFF0B0B0F)
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            items(myGames) { game ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF121218))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Image(
                            painter = painterResource(game.coverRes),
                            contentDescription = game.title,
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(game.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFF181818)) {
                            Text(game.console, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00D9A6))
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
        Text(title, fontWeight = FontWeight.Bold, color = if (selected) Color(0xFF00D9A6) else Color(0xFFA3A3C2))
        Spacer(modifier = Modifier.height(6.dp))
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(if (selected) Color(0xFF00D9A6) else Color.Transparent))
    }
}

data class GameCardInfo(val title: String, val console: String, val coverRes: DrawableResource)

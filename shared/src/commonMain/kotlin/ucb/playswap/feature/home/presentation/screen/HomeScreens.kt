package ucb.playswap.feature.home.presentation.screen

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.*

@Composable
fun HomeFeedScreen(
    onNavigateToDetail: (String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToMyGames: () -> Unit,
    onNavigateToExchanges: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    val vm = koinViewModel<ExchangeViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.catalog("") }

    Scaffold(
        topBar = {
            Surface(
                color = Color(0xFF0B0B0F),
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
                            contentDescription = "Mateo Avatar",
                            modifier = Modifier.size(44.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(stringResource(Res.string.greeting), fontSize = 13.sp, color = Color(0xFFA3A3C2))
                            Text("PlaySwap", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF181818)),
                        contentAlignment = Alignment.Center
                    ) {
                        BellIcon(modifier = Modifier.size(20.dp), color = Color.White)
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
                    }
                }
            )
        },
        containerColor = Color(0xFF0B0B0F)
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(stringResource(Res.string.catalog), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(modifier = Modifier.height(4.dp))
                Text(stringResource(Res.string.catalog_sub), fontSize = 13.sp, color = Color(0xFFA3A3C2))
                Spacer(modifier = Modifier.height(8.dp))
            }
            item {
                LoadStatus(state) { vm.catalog("") }
                if (!state.busy && state.error == null && state.copies.isEmpty()) Text(stringResource(Res.string.empty_copies))
            }
            items(state.copies, key = { it.id }) { copy ->
                CatalogCard(copy) { onNavigateToDetail(copy.id.toString()) }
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
        containerColor = Color(0xFF0B0B0F),
        tonalElevation = 8.dp
    ) {
        val items = listOf("Inicio", "Buscar", "Mis juegos", "Intercambios", "Perfil")

        items.forEachIndexed { index, item ->
            NavigationBarItem(
                selected = currentTab == index,
                onClick = { onTabSelected(index) },
                icon = {
                    val iconColor = if (currentTab == index) Color(0xFF00D9A6) else Color(0xFFA3A3C2)
                    when (index) {
                        0 -> HomeIcon(modifier = Modifier.size(22.dp), color = iconColor)
                        1 -> SearchIcon(modifier = Modifier.size(22.dp), color = iconColor)
                        2 -> BookIcon(modifier = Modifier.size(22.dp), color = iconColor)
                        3 -> RepeatIcon(modifier = Modifier.size(22.dp), color = iconColor)
                        else -> PersonIcon(modifier = Modifier.size(22.dp), color = iconColor)
                    }
                },
                label = { Text(item, fontSize = 11.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFF00D9A6),
                    selectedTextColor = Color(0xFF00D9A6),
                    unselectedIconColor = Color(0xFFA3A3C2),
                    unselectedTextColor = Color(0xFFA3A3C2),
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
    onNavigateToProfile: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val vm = koinViewModel<ExchangeViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(query) { vm.catalog(query) }
    val filters = listOf("PS5", "PS4", "Xbox", "Switch", "1 km", "5 km", "10 km")
    var selectedFilter by remember { mutableStateOf("PS5") }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(Color(0xFF0B0B0F)).statusBarsPadding().padding(top = 16.dp, start = 20.dp, end = 20.dp, bottom = 12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(Res.string.search_hint), color = Color(0xFFA3A3C2)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF8B5CF6),
                        unfocusedBorderColor = Color(0xFF282834),
                        focusedContainerColor = Color(0xFF121218),
                        unfocusedContainerColor = Color(0xFF121218)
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
                            onClick = { selectedFilter = filter },
                            label = { Text(filter) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF00D9A6),
                                selectedLabelColor = Color.Black,
                                containerColor = Color(0xFF181818),
                                labelColor = Color.White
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
                    }
                }
            )
        },
        containerColor = Color(0xFF0B0B0F)
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(stringResource(Res.string.results), fontSize = 11.sp)
                LoadStatus(state) { vm.catalog(query) }
                if (!state.busy && state.error == null && state.copies.isEmpty()) Text(stringResource(Res.string.empty_copies))
            }
            items(state.copies, key = { it.id }) { copy -> CatalogCard(copy) { onNavigateToDetail(copy.id.toString()) } }
        }
    }
}

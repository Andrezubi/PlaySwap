package ucb.playswap.feature.profile.presentation.screen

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
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ucb.playswap.core.theme.FailureText
import ucb.playswap.feature.profile.domain.*
import ucb.playswap.feature.profile.presentation.viewmodel.*
import org.jetbrains.compose.resources.painterResource
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.*
import ucb.playswap.feature.home.presentation.screen.PlaySwapBottomNav

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateMyGames: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToExchanges: () -> Unit,
    onNavigateToChats: () -> Unit = {}
) {
    val vm = koinViewModel<ProfileViewModel>()
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.load() }
    val profile = state.profile
    Scaffold(
        bottomBar = {
            PlaySwapBottomNav(
                currentTab = 4,
                onTabSelected = { tab ->
                    when (tab) {
                        0 -> onNavigateToHome()
                        1 -> onNavigateToSearch()
                        2 -> onNavigateMyGames()
                        3 -> onNavigateToExchanges()

                        5 -> onNavigateToChats()
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Image(
                painter = painterResource(Res.drawable.mateo_avatar),
                contentDescription = null,
                modifier = Modifier.size(90.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(14.dp))
            if (state.busy) LinearProgressIndicator()
            state.error?.let {
                FailureText(it)
                TextButton(onClick = vm::load) { Text(stringResource(Res.string.retry)) }
            }
            if (profile != null) {
                Text(profile.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                        repeat(profile.rating.toInt().coerceIn(0, 5)) { StarIcon(modifier = Modifier.size(14.dp), color = Color(0xFFFFD700)) }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(profile.rating.toString(), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    Text(stringResource(Res.string.review_count, profile.reviewCount), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(modifier = Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(profile.completed.toString(), stringResource(Res.string.completed_count), Modifier.weight(1f))
                    StatCard(profile.available.toString(), stringResource(Res.string.available_count), Modifier.weight(1f))
                    StatCard(profile.wished.toString(), stringResource(Res.string.wished_count), Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(24.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.consoles), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        profile.consoles.forEach { console ->
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)) {
                                Text(console, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(modifier = Modifier.padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.edit_profile), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(">", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onNavigateSettings() },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(modifier = Modifier.padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.settings), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(">", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun StatCard(value: String, label: String, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun RatingScreen(
    onBack: () -> Unit,
    onSubmitRating: () -> Unit
) {
    var comment by remember { mutableStateOf("Todo excelente, el disco está impecable y Sofía fue muy puntual en el Cine Center. ¡Recomendada!") }
    val tags = listOf("Puntual", "Juego impecable", "Amable", "Recomendado", "Buena comunicación")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        BackIcon(modifier = Modifier.size(20.dp), color = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0B0B0F))
            )
        },
        containerColor = Color(0xFF0B0B0F)
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(70.dp).clip(CircleShape).background(Color(0xFF00D9A6).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                CheckIcon(modifier = Modifier.size(36.dp), color = Color(0xFF00D9A6))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("¡Intercambio Completado!", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("Califica tu experiencia de intercambio con Sofía.", fontSize = 13.sp, color = Color(0xFFA3A3C2))

            Spacer(modifier = Modifier.height(20.dp))
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF121218))) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(painter = painterResource(Res.drawable.sofia_avatar), contentDescription = "Sofía", modifier = Modifier.size(44.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Sofía Valenzuela", fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Queru Queru · 14 intercambios", fontSize = 12.sp, color = Color(0xFFA3A3C2))
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text("TU CALIFICACIÓN", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFA3A3C2), letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(4) { StarIcon(modifier = Modifier.size(32.dp), color = Color(0xFF00D9A6)) }
                StarIcon(modifier = Modifier.size(32.dp), color = Color(0xFF282834))
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text("COMENTARIOS RÁPIDOS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFA3A3C2), letterSpacing = 1.sp, modifier = Modifier.align(Alignment.Start))
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEach { tag ->
                    FilterChip(
                        selected = true,
                        onClick = {},
                        label = { Text(tag) },
                        colors = FilterChipDefaults.filterChipColors(containerColor = Color(0xFF121218), selectedContainerColor = Color(0xFF00D9A6).copy(alpha = 0.2f), selectedLabelColor = Color(0xFF00D9A6))
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF282834), unfocusedBorderColor = Color(0xFF282834), focusedContainerColor = Color(0xFF121218), unfocusedContainerColor = Color(0xFF121218))
            )

            Spacer(modifier = Modifier.weight(1f))
            val gradientBrush = Brush.horizontalGradient(listOf(Color(0xFF00D9A6), Color(0xFF8B5CF6)))
            Button(
                onClick = onSubmitRating,
                modifier = Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(gradientBrush),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Text("Enviar calificación", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
fun SettingsScreen(
    preferences: Preferences,
    preferencesVm: PreferencesViewModel,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToMyGames: () -> Unit,
    onNavigateToExchanges: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToChats: () -> Unit = {}
) {
    val profileVm = koinViewModel<ProfileViewModel>()
    val state by profileVm.state.collectAsStateWithLifecycle()
    val storageError by preferencesVm.storageError.collectAsStateWithLifecycle()
    var showHelp by remember { mutableStateOf(false) }
    LaunchedEffect(profileVm) { profileVm.load() }

    Scaffold(
        topBar = {
            Box(modifier = Modifier.statusBarsPadding()) {
                TopAppBar(
                    title = { Text(stringResource(Res.string.settings), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            BackIcon(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onSurface)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            }
        },
        bottomBar = {
            PlaySwapBottomNav(
                currentTab = 4,
                onTabSelected = { tab ->
                    when (tab) {
                        0 -> onNavigateToHome()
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
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).navigationBarsPadding().padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(stringResource(Res.string.settings_sub), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(painter = painterResource(Res.drawable.mateo_avatar), contentDescription = null, modifier = Modifier.size(44.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(state.profile?.name.orEmpty(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            if (state.busy) LinearProgressIndicator()
            state.error?.let {
                FailureText(it)
                TextButton(onClick = profileVm::load) { Text(stringResource(Res.string.retry)) }
            }
            if (storageError) Text(stringResource(Res.string.preference_error), color = MaterialTheme.colorScheme.error)
            Text(stringResource(Res.string.account), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.edit_profile), fontWeight = FontWeight.Bold)
                    ChevronRightIcon(Modifier.size(16.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text(stringResource(Res.string.preferences), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.inbox_title), color = MaterialTheme.colorScheme.onSurface)
                        Switch(checked = preferences.notifications, onCheckedChange = preferencesVm::notifications, colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onSurface, checkedTrackColor = MaterialTheme.colorScheme.secondary))
                    }
                    Text(stringResource(Res.string.language))
                    val currentLanguage = preferences.language ?: androidx.compose.ui.text.intl.Locale.current.language
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("es" to Res.string.spanish, "en" to Res.string.english).forEach { (code, label) ->
                            FilterChip(selected = currentLanguage == code, modifier = Modifier.testTag("language.$code"),
                                onClick = { preferencesVm.language(code) }, label = { Text(stringResource(label)) })
                        }
                    }
                    Text(stringResource(Res.string.theme_label))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTheme.entries.forEach { theme ->
                            val label = when (theme) {
                                AppTheme.System -> Res.string.system
                                AppTheme.Light -> Res.string.light
                                AppTheme.Dark -> Res.string.dark
                            }
                            FilterChip(selected = preferences.theme == theme, onClick = { preferencesVm.theme(theme) },
                                label = { Text(stringResource(label)) })
                        }
                    }
                }
            }

            Card(onClick = { showHelp = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.privacy), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    ChevronRightIcon(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(stringResource(Res.string.logout), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(stringResource(Res.string.version_app), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    if (showHelp) AlertDialog(onDismissRequest = { showHelp = false },
        title = { Text(stringResource(Res.string.privacy)) },
        text = { Text(stringResource(Res.string.privacy_text)) },
        confirmButton = { TextButton(onClick = { showHelp = false }) { Text(stringResource(Res.string.done)) } })
}

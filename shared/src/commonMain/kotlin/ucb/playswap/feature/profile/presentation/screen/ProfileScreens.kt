package ucb.playswap.feature.profile.presentation.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.ucb.ds.components.buttons.PrimaryButton
import edu.ucb.ds.components.cards.PrimaryCard
import edu.ucb.ds.components.labels.SectionLabel
import edu.ucb.ds.components.lists.PrimaryChip
import edu.ucb.ds.components.surfaces.PrimarySurface
import edu.ucb.ds.components.surfaces.PrimaryTopBar
import edu.ucb.ds.components.textfields.PrimaryTextField
import edu.ucb.ds.icons.BackIcon
import edu.ucb.ds.icons.CheckIcon
import edu.ucb.ds.icons.ChevronRightIcon
import edu.ucb.ds.icons.StarIcon
import edu.ucb.ds.theme.PlaySwapDsTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.FailureText
import ucb.playswap.feature.home.presentation.screen.PlaySwapBottomNav
import ucb.playswap.feature.profile.domain.AppTheme
import ucb.playswap.feature.profile.domain.Preferences
import ucb.playswap.feature.profile.presentation.viewmodel.PreferencesEvent
import ucb.playswap.feature.profile.presentation.viewmodel.PreferencesViewModel
import ucb.playswap.feature.profile.presentation.viewmodel.ProfileEffect
import ucb.playswap.feature.profile.presentation.viewmodel.ProfileEvent
import ucb.playswap.feature.profile.presentation.viewmodel.ProfileViewModel
import ucb.playswap.feature.profile.presentation.viewmodel.RatingEffect
import ucb.playswap.feature.profile.presentation.viewmodel.RatingEvent
import ucb.playswap.feature.profile.presentation.viewmodel.RatingViewModel

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateMyGames: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToExchanges: () -> Unit,
    onNavigateToChats: () -> Unit = {},
    vm: ProfileViewModel = koinViewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val colors = PlaySwapDsTheme.colors
    val typography = PlaySwapDsTheme.typography
    val spacing = PlaySwapDsTheme.spacing
    val shapes = PlaySwapDsTheme.shapes

    LaunchedEffect(vm) { vm.onEvent(ProfileEvent.OnLoad) }
    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                ProfileEffect.NavigateToSettings -> onNavigateSettings()
                ProfileEffect.PerformLogout -> Unit
            }
        }
    }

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
        containerColor = colors.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(spacing.xLarge),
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
                TextButton(onClick = { vm.onEvent(ProfileEvent.OnRetry) }) {
                    Text(stringResource(Res.string.retry))
                }
            }
            if (profile != null) {
                Text(profile.name, style = typography.titleLarge, color = colors.onSurface)
                Spacer(modifier = Modifier.height(spacing.medium))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                        repeat(profile.rating.toInt().coerceIn(0, 5)) {
                            StarIcon(modifier = Modifier.size(14.dp), color = colors.starGold)
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        profile.rating.toString(),
                        style = typography.body,
                        fontWeight = FontWeight.Bold,
                        color = colors.secondary
                    )
                    Text(
                        stringResource(Res.string.review_count, profile.reviewCount),
                        style = typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(spacing.xLarge))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.cardInner)) {
                    StatCard(profile.completed.toString(), stringResource(Res.string.completed_count), Modifier.weight(1f))
                    StatCard(profile.available.toString(), stringResource(Res.string.available_count), Modifier.weight(1f))
                    StatCard(profile.wished.toString(), stringResource(Res.string.wished_count), Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(spacing.xLarge))
                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionLabel(stringResource(Res.string.consoles))
                    Spacer(modifier = Modifier.height(spacing.medium))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
                        profile.consoles.forEach { console ->
                            PrimarySurface(
                                shape = shapes.small,
                                color = colors.secondary.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    console,
                                    Modifier.padding(horizontal = spacing.cardInner, vertical = 6.dp),
                                    style = typography.label,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.secondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.xLarge))
            PrimaryCard {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(Res.string.edit_profile), fontWeight = FontWeight.Bold, color = colors.onSurface)
                    Text(">", color = colors.onSurfaceVariant, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(spacing.cardInner))
            PrimaryCard(
                modifier = Modifier.clickable { vm.onEvent(ProfileEvent.OnNavigateSettings) }
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(Res.string.settings), fontWeight = FontWeight.Bold, color = colors.onSurface)
                    Text(">", color = colors.onSurfaceVariant, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun StatCard(value: String, label: String, modifier: Modifier) {
    val colors = PlaySwapDsTheme.colors
    val typography = PlaySwapDsTheme.typography
    PrimaryCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = typography.titleSmall, color = colors.onSurface)
            Spacer(modifier = Modifier.height(PlaySwapDsTheme.spacing.small))
            Text(label, fontSize = 11.sp, color = colors.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatingScreen(
    onBack: () -> Unit,
    onSubmitRating: () -> Unit,
    viewModel: RatingViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                RatingEffect.NavigateBack -> onBack()
                RatingEffect.Submitted -> onSubmitRating()
            }
        }
    }

    PlaySwapDsTheme(dark = true) {
        val colors = PlaySwapDsTheme.colors
        val typography = PlaySwapDsTheme.typography
        val spacing = PlaySwapDsTheme.spacing
        val shapes = PlaySwapDsTheme.shapes

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("") },
                    navigationIcon = {
                        IconButton(onClick = { viewModel.onEvent(RatingEvent.OnBack) }) {
                            BackIcon(modifier = Modifier.size(20.dp), color = colors.onBackground)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
                )
            },
            containerColor = colors.background
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = spacing.xLarge, vertical = spacing.medium),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(70.dp).clip(CircleShape).background(colors.secondary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    CheckIcon(modifier = Modifier.size(36.dp), color = colors.secondary)
                }
                Spacer(modifier = Modifier.height(spacing.large))
                Text("¡Intercambio Completado!", style = typography.headingMedium, color = colors.onBackground)
                Text("Califica tu experiencia de intercambio con Sofía.", style = typography.bodySmall, color = colors.onSurfaceVariant)

                Spacer(modifier = Modifier.height(spacing.screen))
                PrimaryCard {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(Res.drawable.sofia_avatar),
                            contentDescription = "Sofía",
                            modifier = Modifier.size(44.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(spacing.cardInner))
                        Column {
                            Text("Sofía Valenzuela", fontWeight = FontWeight.Bold, color = colors.onSurface)
                            Text("Queru Queru · 14 intercambios", style = typography.label, color = colors.onSurfaceVariant)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.screen))
                SectionLabel("TU CALIFICACIÓN")
                Spacer(modifier = Modifier.height(spacing.medium))
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
                    repeat(state.rating) { StarIcon(modifier = Modifier.size(32.dp), color = colors.secondary) }
                    repeat(5 - state.rating) { StarIcon(modifier = Modifier.size(32.dp), color = colors.surfaceVariant) }
                }

                Spacer(modifier = Modifier.height(spacing.screen))
                SectionLabel("COMENTARIOS RÁPIDOS", modifier = Modifier.align(Alignment.Start))
                Spacer(modifier = Modifier.height(spacing.medium))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.medium),
                    verticalArrangement = Arrangement.spacedBy(spacing.medium)
                ) {
                    state.tags.forEach { tag ->
                        PrimaryChip(
                            label = tag,
                            selected = tag in state.selectedTags,
                            onClick = { viewModel.onEvent(RatingEvent.OnTagToggled(tag)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.surface,
                                selectedContainerColor = colors.secondary.copy(alpha = 0.2f),
                                selectedLabelColor = colors.secondary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.screen))
                PrimaryTextField(
                    value = state.comment,
                    onValueChange = { viewModel.onEvent(RatingEvent.OnCommentChanged(it)) },
                    shape = shapes.input,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.surfaceVariant,
                        unfocusedBorderColor = colors.surfaceVariant,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface
                    )
                )

                Spacer(modifier = Modifier.weight(1f))
                PrimaryButton(
                    label = "Enviar calificación",
                    onClick = { viewModel.onEvent(RatingEvent.OnSubmit) }
                )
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
    onNavigateToChats: () -> Unit = {},
    profileVm: ProfileViewModel = koinViewModel()
) {
    val state by profileVm.state.collectAsStateWithLifecycle()
    val storageError by preferencesVm.storageError.collectAsStateWithLifecycle()
    val colors = PlaySwapDsTheme.colors
    val typography = PlaySwapDsTheme.typography
    val spacing = PlaySwapDsTheme.spacing
    val shapes = PlaySwapDsTheme.shapes

    LaunchedEffect(profileVm) { profileVm.onEvent(ProfileEvent.OnLoad) }
    LaunchedEffect(profileVm) {
        profileVm.effects.collect { effect ->
            when (effect) {
                ProfileEffect.PerformLogout -> onLogout()
                ProfileEffect.NavigateToSettings -> Unit
            }
        }
    }

    Scaffold(
        topBar = {
            PrimaryTopBar(
                title = stringResource(Res.string.settings),
                onBack = onBack,
                backIconColor = colors.onSurface,
                titleColor = colors.onSurface
            )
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
        containerColor = colors.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .padding(spacing.screen)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.large)
        ) {
            Text(stringResource(Res.string.settings_sub), style = typography.bodySmall, color = colors.onSurfaceVariant)

            PrimaryCard {
                Row(modifier = Modifier.padding(spacing.large), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(Res.drawable.mateo_avatar),
                        contentDescription = null,
                        modifier = Modifier.size(44.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(spacing.cardInner))
                    Column {
                        Text(state.profile?.name.orEmpty(), fontWeight = FontWeight.Bold, color = colors.onSurface)
                    }
                }
            }

            if (state.busy) LinearProgressIndicator()
            state.error?.let {
                FailureText(it)
                TextButton(onClick = { profileVm.onEvent(ProfileEvent.OnRetry) }) {
                    Text(stringResource(Res.string.retry))
                }
            }
            if (storageError) Text(stringResource(Res.string.preference_error), color = colors.error)
            SectionLabel(stringResource(Res.string.account))
            PrimaryCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(spacing.large),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(Res.string.edit_profile), fontWeight = FontWeight.Bold)
                    ChevronRightIcon(Modifier.size(16.dp), colors.onSurfaceVariant)
                }
            }

            SectionLabel(stringResource(Res.string.preferences))
            PrimaryCard {
                Column(modifier = Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.cardInner)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(Res.string.inbox_title), color = colors.onSurface)
                        Switch(
                            checked = preferences.notifications,
                            onCheckedChange = { preferencesVm.onEvent(PreferencesEvent.OnNotificationsChange(it)) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onSurface,
                                checkedTrackColor = colors.secondary
                            )
                        )
                    }
                    Text(stringResource(Res.string.language))
                    val currentLanguage = preferences.language ?: Locale.current.language
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
                        listOf("es" to Res.string.spanish, "en" to Res.string.english).forEach { (code, label) ->
                            PrimaryChip(
                                label = stringResource(label),
                                selected = currentLanguage == code,
                                modifier = Modifier.testTag("language.$code"),
                                onClick = { preferencesVm.onEvent(PreferencesEvent.OnLanguageChange(code)) }
                            )
                        }
                    }
                    Text(stringResource(Res.string.theme_label))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
                        AppTheme.entries.forEach { theme ->
                            val label = when (theme) {
                                AppTheme.System -> Res.string.system
                                AppTheme.Light -> Res.string.light
                                AppTheme.Dark -> Res.string.dark
                            }
                            PrimaryChip(
                                label = stringResource(label),
                                selected = preferences.theme == theme,
                                onClick = { preferencesVm.onEvent(PreferencesEvent.OnThemeChange(theme)) }
                            )
                        }
                    }
                }
            }

            PrimaryCard(modifier = Modifier.clickable { profileVm.onEvent(ProfileEvent.OnShowHelp) }) {
                Row(
                    modifier = Modifier.padding(spacing.large),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(Res.string.privacy), color = colors.onSurface, fontWeight = FontWeight.Bold)
                    ChevronRightIcon(modifier = Modifier.size(16.dp), color = colors.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(spacing.large))
            Button(
                onClick = { profileVm.onEvent(ProfileEvent.OnLogout) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = shapes.button,
                colors = ButtonDefaults.buttonColors(containerColor = colors.surface)
            ) {
                Text(stringResource(Res.string.logout), fontWeight = FontWeight.Bold, color = colors.error)
            }
            Spacer(modifier = Modifier.height(spacing.medium))
            Text(
                stringResource(Res.string.version_app),
                style = typography.label,
                color = colors.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(spacing.large))
        }
    }
    if (state.showHelp) {
        AlertDialog(
            onDismissRequest = { profileVm.onEvent(ProfileEvent.OnDismissHelp) },
            title = { Text(stringResource(Res.string.privacy)) },
            text = { Text(stringResource(Res.string.privacy_text)) },
            confirmButton = {
                TextButton(onClick = { profileVm.onEvent(ProfileEvent.OnDismissHelp) }) {
                    Text(stringResource(Res.string.done))
                }
            }
        )
    }
}

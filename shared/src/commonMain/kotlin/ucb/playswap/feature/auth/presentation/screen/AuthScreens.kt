package ucb.playswap.feature.auth.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.ucb.ds.components.buttons.PrimaryButton
import edu.ucb.ds.components.cards.PrimaryCard
import edu.ucb.ds.components.labels.BrandLogoHeader
import edu.ucb.ds.components.textfields.PrimaryTextField
import edu.ucb.ds.icons.CheckIcon
import edu.ucb.ds.icons.EyeIcon
import edu.ucb.ds.icons.EyeOffIcon
import edu.ucb.ds.icons.GamePadIcon
import edu.ucb.ds.icons.PersonIcon
import edu.ucb.ds.icons.PinIcon
import edu.ucb.ds.theme.PlaySwapDsTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.FailureText
import ucb.playswap.feature.auth.presentation.viewmodel.AuthEffect
import ucb.playswap.feature.auth.presentation.viewmodel.AuthEvent
import ucb.playswap.feature.auth.presentation.viewmodel.AuthViewModel
import ucb.playswap.feature.auth.presentation.viewmodel.ConsoleSelectionEffect
import ucb.playswap.feature.auth.presentation.viewmodel.ConsoleSelectionEvent
import ucb.playswap.feature.auth.presentation.viewmodel.ConsoleSelectionViewModel
import ucb.playswap.feature.auth.presentation.viewmodel.ProfileCreationEffect
import ucb.playswap.feature.auth.presentation.viewmodel.ProfileCreationEvent
import ucb.playswap.feature.auth.presentation.viewmodel.ProfileCreationViewModel
import ucb.playswap.feature.auth.presentation.viewmodel.SplashEffect
import ucb.playswap.feature.auth.presentation.viewmodel.SplashEvent
import ucb.playswap.feature.auth.presentation.viewmodel.SplashViewModel
import ucb.playswap.feature.auth.presentation.viewmodel.WelcomeEffect
import ucb.playswap.feature.auth.presentation.viewmodel.WelcomeEvent
import ucb.playswap.feature.auth.presentation.viewmodel.WelcomeViewModel

@Composable
fun SplashScreen(
    onNavigateToWelcome: () -> Unit,
    onNavigateToHome: () -> Unit = onNavigateToWelcome,
    viewModel: SplashViewModel = koinViewModel()
) {
    val colors = PlaySwapDsTheme.colors
    val typography = PlaySwapDsTheme.typography
    val spacing = PlaySwapDsTheme.spacing

    LaunchedEffect(viewModel) {
        viewModel.onEvent(SplashEvent.OnStart)
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SplashEffect.NavigateToWelcome -> onNavigateToWelcome()
                SplashEffect.NavigateToHome -> onNavigateToHome()
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(colors.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(PlaySwapDsTheme.shapes.card)
                    .background(colors.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                GamePadIcon(modifier = Modifier.size(32.dp), color = colors.secondary)
            }
            Spacer(modifier = Modifier.height(spacing.large))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Play", style = typography.display, color = colors.onBackground)
                Text("Swap", style = typography.display, color = colors.secondary)
            }
            Spacer(modifier = Modifier.height(spacing.small))
            Text(
                "COCHABAMBA",
                style = typography.label,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant,
                letterSpacing = 2.sp
            )
        }

        Box(
            modifier = Modifier.fillMaxSize().padding(bottom = spacing.xxxLarge),
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                stringResource(Res.string.version_city),
                style = typography.label,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WelcomeScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToRegister: () -> Unit,
    viewModel: WelcomeViewModel = koinViewModel()
) {
    val colors = PlaySwapDsTheme.colors
    val typography = PlaySwapDsTheme.typography
    val spacing = PlaySwapDsTheme.spacing
    val shapes = PlaySwapDsTheme.shapes

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                WelcomeEffect.NavigateToLogin -> onNavigateToLogin()
                WelcomeEffect.NavigateToRegister -> onNavigateToRegister()
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(spacing.xLarge),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandLogoHeader()

            Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(shapes.cardLarge)
                        .background(colors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(Res.drawable.welcome_illustration),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(spacing.xxLarge))

                Text(
                    text = stringResource(Res.string.welcome_title),
                    style = typography.heading,
                    color = colors.onBackground,
                    lineHeight = 32.sp
                )

                Spacer(modifier = Modifier.height(spacing.cardInner))

                Text(
                    text = stringResource(Res.string.welcome_intro),
                    style = typography.body,
                    color = colors.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = spacing.large),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PrimaryButton(
                    label = stringResource(Res.string.get_started),
                    onClick = { viewModel.onEvent(WelcomeEvent.OnGetStarted) },
                    height = 54.dp,
                    shape = shapes.buttonLarge,
                    fontSize = 16.sp
                )

                Spacer(modifier = Modifier.height(spacing.large))

                Row(
                    modifier = Modifier
                        .testTag("welcome.login")
                        .clickable { viewModel.onEvent(WelcomeEvent.OnSignIn) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(Res.string.has_account),
                        style = typography.body,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        stringResource(Res.string.sign_in),
                        style = typography.body,
                        fontWeight = FontWeight.Bold,
                        color = colors.secondary
                    )
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    viewModel: AuthViewModel = koinViewModel(),
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = PlaySwapDsTheme.colors
    val typography = PlaySwapDsTheme.typography
    val spacing = PlaySwapDsTheme.spacing
    val shapes = PlaySwapDsTheme.shapes

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                AuthEffect.NavigateToHome -> onLoginSuccess()
                AuthEffect.NavigateToRegister -> onNavigateToRegister()
                is AuthEffect.RegistrationSuccess -> Unit
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(spacing.xLarge)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BrandLogoHeader()

                Spacer(modifier = Modifier.height(36.dp))
                Text(
                    stringResource(Res.string.welcome_back),
                    style = typography.headingLarge,
                    color = colors.onBackground
                )
                Spacer(modifier = Modifier.height(spacing.medium))
                Text(
                    stringResource(Res.string.welcome_desc),
                    style = typography.body,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(spacing.xxLarge))

                Text(
                    stringResource(Res.string.email),
                    style = typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                PrimaryTextField(
                    value = state.email,
                    onValueChange = { viewModel.onEvent(AuthEvent.OnEmailChanged(it)) },
                    modifier = Modifier.testTag("login.email"),
                    shape = shapes.input
                )

                Spacer(modifier = Modifier.height(spacing.large))

                Text(
                    stringResource(Res.string.password),
                    style = typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                PrimaryTextField(
                    value = state.password,
                    visualTransformation = if (state.passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    onValueChange = { viewModel.onEvent(AuthEvent.OnPasswordChanged(it)) },
                    trailingIcon = {
                        IconButton(onClick = { viewModel.onEvent(AuthEvent.OnTogglePasswordVisibility) }) {
                            if (state.passwordVisible) {
                                EyeIcon(modifier = Modifier.size(20.dp), color = colors.secondary)
                            } else {
                                EyeOffIcon(modifier = Modifier.size(20.dp), color = colors.onSurfaceVariant)
                            }
                        }
                    },
                    modifier = Modifier.testTag("login.password"),
                    shape = shapes.input
                )

                Spacer(modifier = Modifier.height(spacing.cardInner))
                state.error?.let { FailureText(it) }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = spacing.xxxLarge, bottom = spacing.large)
            ) {
                PrimaryButton(
                    label = stringResource(Res.string.login),
                    enabled = !state.isLoading,
                    onClick = { viewModel.onEvent(AuthEvent.OnSubmitLogin) },
                    modifier = Modifier.testTag("login.submit"),
                    height = 54.dp,
                    shape = shapes.buttonLarge,
                    fontSize = 16.sp
                )

                Spacer(modifier = Modifier.height(spacing.large))
                TextButton(onClick = { viewModel.onEvent(AuthEvent.OnNavigateToRegister) }) {
                    Text(stringResource(Res.string.create_account), color = colors.onSurfaceVariant, fontSize = 14.sp)
                }
                Spacer(modifier = Modifier.height(spacing.large))
                Text(
                    stringResource(Res.string.login_terms),
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
fun ConsoleSelectionScreen(
    onConsoleSelected: () -> Unit,
    viewModel: ConsoleSelectionViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ConsoleSelectionEffect.NavigateToProfileCreation -> onConsoleSelected()
            }
        }
    }

    PlaySwapDsTheme(dark = true) {
        val colors = PlaySwapDsTheme.colors
        val typography = PlaySwapDsTheme.typography
        val spacing = PlaySwapDsTheme.spacing
        val shapes = PlaySwapDsTheme.shapes

        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(spacing.xLarge)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(spacing.cardInner))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(shapes.badge)
                        .background(colors.surfaceVariant)
                ) {
                    Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(0.4f).background(colors.secondary))
                }
                Spacer(modifier = Modifier.height(spacing.xxxLarge))

                Text("¿Qué consolas tienes?", style = typography.heading, color = colors.onBackground)
                Spacer(modifier = Modifier.height(spacing.medium))
                Text(
                    "Selecciona todas las plataformas en las que te gustaría intercambiar juegos.",
                    style = typography.body,
                    color = colors.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(spacing.xxLarge))

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    state.consoles.forEachIndexed { index, console ->
                        PrimaryCard(
                            modifier = Modifier.clickable {
                                viewModel.onEvent(ConsoleSelectionEvent.OnToggleConsole(index))
                            },
                            shape = shapes.card,
                            containerColor = colors.surface,
                            border = BorderStroke(
                                1.dp,
                                if (console.selected) colors.secondary else colors.surfaceVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(spacing.large),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (console.selected) colors.secondary.copy(alpha = 0.2f)
                                                else colors.surfaceVariant
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (console.selected) {
                                            CheckIcon(modifier = Modifier.size(16.dp), color = colors.secondary)
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.onSurfaceVariant.copy(alpha = 0.4f))
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Text(console.name, style = typography.bodyLarge, color = colors.onSurface)
                                }
                                if (console.selected) {
                                    CheckIcon(modifier = Modifier.size(18.dp), color = colors.secondary)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.xxxLarge))

                PrimaryButton(
                    label = "Continuar",
                    onClick = { viewModel.onEvent(ConsoleSelectionEvent.OnContinue) },
                    height = 54.dp,
                    shape = shapes.buttonLarge,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(spacing.large))
            }
        }
    }
}

@Composable
fun ProfileCreationScreen(
    onProfileCreated: () -> Unit,
    viewModel: ProfileCreationViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ProfileCreationEffect.NavigateToLogin -> onProfileCreated()
            }
        }
    }

    PlaySwapDsTheme(dark = true) {
        val colors = PlaySwapDsTheme.colors
        val typography = PlaySwapDsTheme.typography
        val spacing = PlaySwapDsTheme.spacing
        val shapes = PlaySwapDsTheme.shapes

        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(spacing.xLarge)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(spacing.cardInner))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(shapes.badge)
                        .background(colors.surfaceVariant)
                ) {
                    Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(0.7f).background(colors.secondary))
                }
                Spacer(modifier = Modifier.height(spacing.xxLarge))

                Text("Crea tu perfil", style = typography.heading, color = colors.onBackground)
                Spacer(modifier = Modifier.height(spacing.medium))
                Text(
                    "Queremos que tengas la mejor experiencia conectando con tu comunidad local.",
                    style = typography.body,
                    color = colors.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(spacing.xLarge))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(64.dp).clip(CircleShape).background(colors.surfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        PersonIcon(modifier = Modifier.size(32.dp), color = colors.secondary)
                    }
                    Spacer(modifier = Modifier.width(spacing.large))
                    Column {
                        Text("Foto de perfil", style = typography.bodyLarge, color = colors.onBackground)
                        Text("Sube una imagen para tu cuenta", style = typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.height(spacing.xLarge))

                Text("Nombre Completo", style = typography.bodySmall, color = colors.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                PrimaryTextField(
                    value = state.username,
                    onValueChange = { viewModel.onEvent(ProfileCreationEvent.OnUsernameChanged(it)) },
                    shape = shapes.input,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.surfaceVariant,
                        unfocusedBorderColor = colors.surfaceVariant,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface
                    )
                )

                Spacer(modifier = Modifier.height(spacing.large))

                Text("Zona / Barrio (Cochabamba)", style = typography.bodySmall, color = colors.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                PrimaryTextField(
                    value = state.location,
                    onValueChange = { viewModel.onEvent(ProfileCreationEvent.OnLocationChanged(it)) },
                    shape = shapes.input,
                    trailingIcon = {
                        PinIcon(modifier = Modifier.size(20.dp), color = colors.secondary)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.secondary,
                        unfocusedBorderColor = colors.secondary,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface
                    )
                )

                Spacer(modifier = Modifier.height(spacing.large))

                Text("Biografía / ¿Qué buscas jugar?", style = typography.bodySmall, color = colors.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                PrimaryTextField(
                    value = state.bio,
                    onValueChange = { viewModel.onEvent(ProfileCreationEvent.OnBioChanged(it)) },
                    modifier = Modifier.height(110.dp),
                    shape = shapes.input,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.surfaceVariant,
                        unfocusedBorderColor = colors.surfaceVariant,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface
                    )
                )

                Spacer(modifier = Modifier.height(spacing.xxxLarge))

                PrimaryButton(
                    label = "Crear perfil",
                    onClick = { viewModel.onEvent(ProfileCreationEvent.OnSubmit) },
                    height = 54.dp,
                    shape = shapes.buttonLarge,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(spacing.large))
            }
        }
    }
}

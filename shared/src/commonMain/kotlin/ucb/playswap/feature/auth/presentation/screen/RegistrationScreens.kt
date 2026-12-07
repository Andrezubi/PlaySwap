package ucb.playswap.feature.auth.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.ucb.ds.components.buttons.PrimaryButton
import edu.ucb.ds.icons.CheckIcon
import edu.ucb.ds.icons.PersonIcon
import edu.ucb.ds.icons.PinIcon
import edu.ucb.ds.theme.PlaySwapDsTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.*
import ucb.playswap.feature.auth.domain.model.GeoLocation
import ucb.playswap.feature.auth.domain.model.RegisterData
import ucb.playswap.feature.auth.presentation.component.LocationPicker
import ucb.playswap.feature.auth.presentation.viewmodel.AuthEvent
import ucb.playswap.feature.auth.presentation.viewmodel.AuthViewModel

@Composable
fun RegistrationConsoleSelectionScreen(
    viewModel: AuthViewModel = koinViewModel(),
    onContinue: (List<Long>) -> Unit
) {

    val state by viewModel.state
        .collectAsStateWithLifecycle()

    val colors = MaterialTheme.colorScheme

    val typography = MaterialTheme.typography

    LaunchedEffect(viewModel) {

        if (!viewModel.state.value.consolesLoaded) {

            viewModel.emitEvent(
                AuthEvent.LoadConsoles
            )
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
                .padding(PlaySwapDsTheme.spacing.screen)
                .verticalScroll(
                    rememberScrollState()
                ),
            verticalArrangement = Arrangement.spacedBy(
                PlaySwapSpacing.Large
            )
        ) {

            Spacer(
                modifier = Modifier.height(
                    PlaySwapSpacing.Medium
                )
            )

            PlaySwapProgress(0.4f)

            Spacer(
                modifier = Modifier.height(
                    PlaySwapSpacing.Large
                )
            )

            Text(
                text = stringResource(
                    Res.string.register_consoles_title
                ),
                style = PlaySwapDsTheme.typography.headingMedium,
                color = colors.onBackground
            )

            Text(
                text = stringResource(
                    Res.string.register_consoles_description
                ),
                style = typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            when {

                state.isLoadingConsoles -> {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {

                        CircularProgressIndicator(
                            color = colors.secondary
                        )
                    }
                }

                state.consoleError != null -> {

                    state.consoleError?.let {

                        FailureText(it)
                    }

                    OutlinedButton(
                        onClick = {

                            viewModel.emitEvent(
                                AuthEvent.LoadConsoles
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Text(
                            stringResource(
                                Res.string.register_retry
                            )
                        )
                    }
                }

                state.consoles.isEmpty() -> {

                    Text(
                        text = stringResource(
                            Res.string.register_no_consoles
                        ),
                        style = typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                else -> {

                    state.consoles.forEach { console ->

                        val selected =
                            console.id in state.selectedConsoleIds

                        val primary =
                            state.selectedConsoleIds
                                .firstOrNull() == console.id

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(
                                    "register.console.${console.id}"
                                )
                                .clickable {

                                    viewModel.emitEvent(
                                        AuthEvent.ToggleConsole(
                                            console.id
                                        )
                                    )
                                },
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = colors.surface
                            ),
                            border = BorderStroke(
                                width = 1.dp,
                                color =
                                    if (selected) {
                                        colors.secondary
                                    } else {
                                        colors.outlineVariant
                                    }
                            )
                        ) {

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        PlaySwapSpacing.Large
                                    ),
                                verticalAlignment =
                                    Alignment.CenterVertically,
                                horizontalArrangement =
                                    Arrangement.spacedBy(
                                        PlaySwapSpacing.Medium
                                    )
                            ) {

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) {

                                                colors.secondaryContainer

                                            } else {

                                                colors.surfaceVariant
                                            }
                                        ),
                                    contentAlignment =
                                        Alignment.Center
                                ) {

                                    if (selected) {

                                        CheckIcon(
                                            modifier = Modifier.size(16.dp),
                                            color =
                                                colors.onSecondaryContainer
                                        )

                                    } else {

                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    colors.onSurfaceVariant
                                                )
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {

                                    Text(
                                        text = console.name,
                                        style = typography.titleMedium,
                                        color = colors.onSurface
                                    )

                                    if (primary) {

                                        Text(
                                            text = stringResource(
                                                Res.string.register_primary_console
                                            ),
                                            style = typography.labelSmall,
                                            color = colors.secondary
                                        )
                                    }
                                }

                                if (selected) {

                                    CheckIcon(
                                        modifier = Modifier.size(18.dp),
                                        color = colors.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(
                modifier = Modifier.height(
                    PlaySwapSpacing.Large
                )
            )

            PrimaryButton(
                label = stringResource(
                    Res.string.register_continue
                ),
                enabled =
                    state.consolesLoaded &&
                            !state.isLoadingConsoles &&
                            state.consoleError == null,
                modifier = Modifier.testTag(
                    "register.consoles.continue"
                ),
                onClick = {

                    onContinue(
                        state.selectedConsoleIds
                    )
                }
            )
        }
    }
}

@Composable
fun RegistrationProfileScreen(
    consoleIds: List<Long>,
    viewModel: AuthViewModel = koinViewModel(),
    onProfileCreated: () -> Unit
) {

    val state by viewModel.state
        .collectAsStateWithLifecycle()

    val colors = MaterialTheme.colorScheme

    val typography = MaterialTheme.typography

    var username by rememberSaveable {
        mutableStateOf("")
    }

    var name by rememberSaveable {
        mutableStateOf("")
    }

    var lastname by rememberSaveable {
        mutableStateOf("")
    }

    var email by rememberSaveable {
        mutableStateOf("")
    }

    var password by remember {
        mutableStateOf("")
    }

    var confirmPassword by remember {
        mutableStateOf("")
    }

    var biography by rememberSaveable {
        mutableStateOf("")
    }

    var latitude by rememberSaveable {
        mutableStateOf<Double?>(null)
    }

    var longitude by rememberSaveable {
        mutableStateOf<Double?>(null)
    }

    val selectedLocation =
        latitude?.let { lat ->

            longitude?.let { lon ->

                GeoLocation(lat, lon)
            }
        }

    var passwordMismatch by remember {
        mutableStateOf(false)
    }

    val formEnabled =
        !state.isLoading &&
                !state.registrationCompleted

    val currentOnProfileCreated =
        rememberUpdatedState(onProfileCreated)

    LaunchedEffect(state.registrationCompleted) {

        if (state.registrationCompleted) {

            password = ""

            confirmPassword = ""

            currentOnProfileCreated.value()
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
                .imePadding()
                .padding(PlaySwapDsTheme.spacing.screen)
                .verticalScroll(
                    rememberScrollState()
                )
        ) {

            Spacer(
                modifier = Modifier.height(
                    PlaySwapSpacing.Medium
                )
            )

            PlaySwapProgress(0.7f)

            Spacer(
                modifier = Modifier.height(
                    PlaySwapSpacing.Section
                )
            )

            Text(
                text = stringResource(
                    Res.string.register_profile_title
                ),
                style = PlaySwapDsTheme.typography.headingMedium,
                color = colors.onBackground
            )

            Spacer(
                modifier = Modifier.height(
                    PlaySwapSpacing.Small
                )
            )

            Text(
                text = stringResource(
                    Res.string.register_profile_description
                ),
                style = typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            Spacer(
                modifier = Modifier.height(
                    PlaySwapSpacing.ExtraLarge
                )
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement =
                    Arrangement.spacedBy(
                        PlaySwapSpacing.Large
                    )
            ) {

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {

                    PersonIcon(
                        modifier = Modifier.size(32.dp),
                        color = colors.secondary
                    )
                }

                Column {

                    Text(
                        text = stringResource(
                            Res.string.register_profile_picture
                        ),
                        style = typography.titleMedium,
                        color = colors.onSurface
                    )

                    Text(
                        text = stringResource(
                            Res.string.register_picture_later
                        ),
                        style = typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            Spacer(
                modifier = Modifier.height(
                    PlaySwapSpacing.ExtraLarge
                )
            )

            PlaySwapFormField(
                label = stringResource(
                    Res.string.register_username
                ),
                value = username,
                onValueChange = {

                    username = it

                    viewModel.emitEvent(
                        AuthEvent.ClearError
                    )
                },
                enabled = formEnabled,
                testTag = "register.username"
            )

            PlaySwapFormField(
                label = stringResource(
                    Res.string.register_name
                ),
                value = name,
                onValueChange = { name = it },
                enabled = formEnabled,
                testTag = "register.name"
            )

            PlaySwapFormField(
                label = stringResource(
                    Res.string.register_lastname
                ),
                value = lastname,
                onValueChange = { lastname = it },
                enabled = formEnabled,
                testTag = "register.lastname"
            )

            PlaySwapFormField(
                label = stringResource(
                    Res.string.email
                ),
                value = email,
                onValueChange = {

                    email = it

                    viewModel.emitEvent(
                        AuthEvent.ClearError
                    )
                },
                keyboardType = KeyboardType.Email,
                enabled = formEnabled,
                testTag = "register.email"
            )

            PlaySwapFormField(
                label = stringResource(
                    Res.string.password
                ),
                value = password,
                onValueChange = {

                    password = it

                    passwordMismatch = false
                },
                isPassword = true,
                keyboardType = KeyboardType.Password,
                enabled = formEnabled,
                testTag = "register.password"
            )

            PlaySwapFormField(
                label = stringResource(
                    Res.string.register_confirm_password
                ),
                value = confirmPassword,
                onValueChange = {

                    confirmPassword = it

                    passwordMismatch = false
                },
                isPassword = true,
                keyboardType = KeyboardType.Password,
                enabled = formEnabled,
                testTag = "register.confirmPassword",
                isError = passwordMismatch
            )

            if (passwordMismatch) {

                Text(
                    text = stringResource(
                        Res.string.register_password_mismatch
                    ),
                    style = typography.bodySmall,
                    color = colors.error
                )

                Spacer(
                    modifier = Modifier.height(
                        PlaySwapSpacing.Medium
                    )
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement =
                    Arrangement.spacedBy(
                        PlaySwapSpacing.Small
                    )
            ) {

                PinIcon(
                    modifier = Modifier.size(20.dp),
                    color = colors.secondary
                )

                Text(
                    text = stringResource(
                        Res.string.register_location
                    ),
                    style = typography.titleSmall,
                    color = colors.onSurfaceVariant
                )
            }

            Spacer(
                modifier = Modifier.height(
                    PlaySwapSpacing.Small
                )
            )

            Text(
                text = stringResource(
                    Res.string.register_location_description
                ),
                style = typography.bodySmall,
                color = colors.onSurfaceVariant
            )

            Spacer(
                modifier = Modifier.height(
                    PlaySwapSpacing.Medium
                )
            )

            LocationPicker(
                location = selectedLocation,
                onLocationChanged = { location ->

                    latitude = location?.latitude

                    longitude = location?.longitude

                    viewModel.emitEvent(
                        AuthEvent.ClearError
                    )
                },
                enabled = formEnabled,
                modifier = Modifier.testTag(
                    "register.location"
                )
            )

            Spacer(
                modifier = Modifier.height(
                    PlaySwapSpacing.ExtraLarge
                )
            )

            PlaySwapFormField(
                label = stringResource(
                    Res.string.register_biography
                ),
                value = biography,
                onValueChange = {

                    if (it.length <= 500) {

                        biography = it
                    }
                },
                singleLine = false,
                enabled = formEnabled,
                testTag = "register.biography",
                minLines = 4
            )

            Text(
                text = "${biography.length}/500",
                style = typography.labelSmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.align(
                    Alignment.End
                )
            )

            state.error?.let { failure ->

                Spacer(
                    modifier = Modifier.height(
                        PlaySwapSpacing.Medium
                    )
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register.error")
                ) {

                    FailureText(failure)
                }
            }

            Spacer(
                modifier = Modifier.height(
                    PlaySwapSpacing.Section
                )
            )

            PlaySwapLoadingAction(
                label = stringResource(
                    Res.string.register_create_profile
                ),
                enabled = formEnabled,
                loading = state.isLoading,
                modifier = Modifier.testTag(
                    "register.submit"
                ),
                onClick = submit@{

                    passwordMismatch =
                        password != confirmPassword

                    if (passwordMismatch) {

                        return@submit
                    }

                    viewModel.emitEvent(

                        AuthEvent.OnRegister(

                            RegisterData(
                                username = username,
                                name = name,
                                lastname = lastname,
                                email = email,
                                password = password,
                                biography = biography,
                                location = selectedLocation,
                                consoleIds = consoleIds
                            )
                        )
                    )
                }
            )

            Spacer(
                modifier = Modifier.height(
                    PlaySwapSpacing.Large
                )
            )
        }
    }
}
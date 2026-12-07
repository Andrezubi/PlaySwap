package ucb.playswap.feature.auth.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import playswap.shared.generated.resources.*
import ucb.playswap.core.theme.CheckIcon
import ucb.playswap.core.theme.PersonIcon
import ucb.playswap.core.theme.PinIcon
import ucb.playswap.core.theme.FailureText
import ucb.playswap.feature.auth.domain.model.GeoLocation
import ucb.playswap.feature.auth.domain.model.RegisterData
import ucb.playswap.feature.auth.presentation.viewmodel.AuthEvent
import ucb.playswap.feature.auth.presentation.viewmodel.AuthViewModel

private val RegistrationBackground = Color(0xFF0B0B0F)
private val RegistrationSurface = Color(0xFF121218)
private val RegistrationBorder = Color(0xFF282834)
private val RegistrationSecondaryText = Color(0xFFA3A3C2)
private val RegistrationGreen = Color(0xFF00D9A6)
private val RegistrationPurple = Color(0xFF8B5CF6)

// =========================================
// CONSOLE SELECTION SCREEN
// =========================================

@Composable
fun RegistrationConsoleSelectionScreen(
    viewModel: AuthViewModel = koinViewModel(),
    onContinue: (List<Long>) -> Unit
) {

    val state by viewModel.state
        .collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {

        if (!viewModel.state.value.consolesLoaded) {

            viewModel.emitEvent(
                AuthEvent.LoadConsoles
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = RegistrationBackground
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp)
                .verticalScroll(
                    rememberScrollState()
                )
        ) {

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            RegistrationProgress(0.4f)

            Spacer(
                modifier = Modifier.height(32.dp)
            )

            Text(
                text = stringResource(
                    Res.string.register_consoles_title
                ),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            Text(
                text = stringResource(
                    Res.string.register_consoles_description
                ),
                fontSize = 14.sp,
                color = RegistrationSecondaryText,
                lineHeight = 20.sp
            )

            Spacer(
                modifier = Modifier.height(28.dp)
            )

            when {

                state.isLoadingConsoles -> {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment =
                            Alignment.Center
                    ) {

                        CircularProgressIndicator(
                            color = RegistrationGreen
                        )
                    }
                }

                state.consoleError != null -> {

                    state.consoleError?.let {

                        FailureText(it)
                    }

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )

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
                        color = RegistrationSecondaryText
                    )
                }

                else -> {

                    Column(
                        verticalArrangement =
                            Arrangement.spacedBy(14.dp)
                    ) {

                        state.consoles.forEach { console ->

                            val selected =
                                console.id in
                                        state.selectedConsoleIds

                            val primary =
                                state.selectedConsoleIds
                                    .firstOrNull() ==
                                        console.id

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
                                shape =
                                    RoundedCornerShape(16.dp),
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor =
                                            RegistrationSurface
                                    ),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color =
                                        if (selected) {
                                            RegistrationGreen
                                        } else {
                                            RegistrationBorder
                                        }
                                )
                            ) {

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement =
                                        Arrangement.SpaceBetween,
                                    verticalAlignment =
                                        Alignment.CenterVertically
                                ) {

                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment =
                                            Alignment.CenterVertically
                                    ) {

                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) {
                                                        RegistrationGreen.copy(
                                                            alpha = 0.2f
                                                        )
                                                    } else {
                                                        RegistrationBorder
                                                    }
                                                ),
                                            contentAlignment =
                                                Alignment.Center
                                        ) {

                                            if (selected) {

                                                CheckIcon(
                                                    modifier =
                                                        Modifier.size(16.dp),
                                                    color =
                                                        RegistrationGreen
                                                )

                                            } else {

                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            RegistrationSecondaryText
                                                                .copy(alpha = 0.4f)
                                                        )
                                                )
                                            }
                                        }

                                        Spacer(
                                            modifier =
                                                Modifier.width(14.dp)
                                        )

                                        Column {

                                            Text(
                                                text = console.name,
                                                fontSize = 16.sp,
                                                fontWeight =
                                                    FontWeight.Bold,
                                                color = Color.White
                                            )

                                            if (primary) {

                                                Text(
                                                    text = stringResource(
                                                        Res.string.register_primary_console
                                                    ),
                                                    fontSize = 12.sp,
                                                    color =
                                                        RegistrationGreen
                                                )
                                            }
                                        }
                                    }

                                    if (selected) {

                                        CheckIcon(
                                            modifier =
                                                Modifier.size(18.dp),
                                            color =
                                                RegistrationGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(
                modifier = Modifier.height(32.dp)
            )

            RegistrationButton(
                text = stringResource(
                    Res.string.register_continue
                ),
                enabled = state.consolesLoaded &&
                        !state.isLoadingConsoles &&
                        state.consoleError == null,
                loading = false,
                testTag = "register.consoles.continue",
                onClick = {

                    onContinue(
                        state.selectedConsoleIds
                    )
                }
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )
        }
    }
}

// =========================================
// PROFILE CREATION SCREEN
// =========================================

@Composable
fun RegistrationProfileScreen(
    consoleIds: List<Long>,
    viewModel: AuthViewModel = koinViewModel(),
    onProfileCreated: () -> Unit
) {

    val state by viewModel.state
        .collectAsStateWithLifecycle()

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

    // Do not persist the password using
    // rememberSaveable or local storage.

    var password by remember {
        mutableStateOf("")
    }

    var confirmPassword by remember {
        mutableStateOf("")
    }

    var biography by rememberSaveable {
        mutableStateOf("")
    }

    // Prepared for the interactive map
    // in the next implementation delivery.

    var latitudeText by rememberSaveable {
        mutableStateOf("")
    }

    var longitudeText by rememberSaveable {
        mutableStateOf("")
    }

    var passwordMismatch by remember {
        mutableStateOf(false)
    }

    var locationError by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(viewModel) {

        viewModel.registrationSuccess.collect {

            password = ""

            confirmPassword = ""

            onProfileCreated()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = RegistrationBackground
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(24.dp)
                .verticalScroll(
                    rememberScrollState()
                )
        ) {

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            RegistrationProgress(0.7f)

            Spacer(
                modifier = Modifier.height(28.dp)
            )

            Text(
                text = stringResource(
                    Res.string.register_profile_title
                ),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            Text(
                text = stringResource(
                    Res.string.register_profile_description
                ),
                fontSize = 14.sp,
                color = RegistrationSecondaryText,
                lineHeight = 20.sp
            )

            Spacer(
                modifier = Modifier.height(24.dp)
            )

            // =====================================
            // PROFILE PICTURE PLACEHOLDER
            // =====================================

            Row(
                verticalAlignment =
                    Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF181818)),
                    contentAlignment = Alignment.Center
                ) {

                    PersonIcon(
                        modifier = Modifier.size(32.dp),
                        color = RegistrationGreen
                    )
                }

                Spacer(
                    modifier = Modifier.width(16.dp)
                )

                Column {

                    Text(
                        text = stringResource(
                            Res.string.register_profile_picture
                        ),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Text(
                        text = stringResource(
                            Res.string.register_picture_later
                        ),
                        fontSize = 13.sp,
                        color =
                            RegistrationSecondaryText
                    )
                }
            }

            Spacer(
                modifier = Modifier.height(24.dp)
            )

            // =====================================
            // USERNAME
            // =====================================

            RegistrationField(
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
                enabled = !state.isLoading,
                testTag = "register.username"
            )

            // =====================================
            // FIRST NAME
            // =====================================

            RegistrationField(
                label = stringResource(
                    Res.string.register_name
                ),
                value = name,
                onValueChange = { name = it },
                enabled = !state.isLoading,
                testTag = "register.name"
            )

            // =====================================
            // LAST NAME
            // =====================================

            RegistrationField(
                label = stringResource(
                    Res.string.register_lastname
                ),
                value = lastname,
                onValueChange = { lastname = it },
                enabled = !state.isLoading,
                testTag = "register.lastname"
            )

            // =====================================
            // EMAIL
            // =====================================

            RegistrationField(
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
                enabled = !state.isLoading,
                testTag = "register.email"
            )

            // =====================================
            // PASSWORD
            // =====================================

            RegistrationField(
                label = stringResource(
                    Res.string.password
                ),
                value = password,
                onValueChange = {

                    password = it

                    passwordMismatch = false
                },
                isPassword = true,
                keyboardType =
                    KeyboardType.Password,
                enabled = !state.isLoading,
                testTag = "register.password"
            )

            RegistrationField(
                label = stringResource(
                    Res.string.register_confirm_password
                ),
                value = confirmPassword,
                onValueChange = {

                    confirmPassword = it

                    passwordMismatch = false
                },
                isPassword = true,
                keyboardType =
                    KeyboardType.Password,
                enabled = !state.isLoading,
                testTag = "register.confirmPassword",
                isError = passwordMismatch
            )

            if (passwordMismatch) {

                Text(
                    text = stringResource(
                        Res.string.register_password_mismatch
                    ),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp
                )

                Spacer(
                    modifier = Modifier.height(12.dp)
                )
            }

            // =====================================
            // LOCATION
            // Temporary coordinate input.
            // Replaced by the map in delivery 3.
            // =====================================

            Row(
                verticalAlignment =
                    Alignment.CenterVertically
            ) {

                PinIcon(
                    modifier = Modifier.size(20.dp),
                    color = RegistrationGreen
                )

                Spacer(
                    modifier = Modifier.width(8.dp)
                )

                Text(
                    text = stringResource(
                        Res.string.register_location
                    ),
                    fontSize = 14.sp,
                    color =
                        RegistrationSecondaryText,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            Text(
                text = stringResource(
                    Res.string.register_location_description
                ),
                fontSize = 12.sp,
                color = RegistrationSecondaryText
            )

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    RegistrationField(
                        label = stringResource(
                            Res.string.register_latitude
                        ),
                        value = latitudeText,
                        onValueChange = {

                            latitudeText = it

                            locationError = false
                        },
                        enabled = !state.isLoading,
                        testTag = "register.latitude",
                        isError = locationError
                    )
                }

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    RegistrationField(
                        label = stringResource(
                            Res.string.register_longitude
                        ),
                        value = longitudeText,
                        onValueChange = {

                            longitudeText = it

                            locationError = false
                        },
                        enabled = !state.isLoading,
                        testTag = "register.longitude",
                        isError = locationError
                    )
                }
            }

            if (locationError) {

                Text(
                    text = stringResource(
                        Res.string.register_location_invalid
                    ),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.error
                )

                Spacer(
                    modifier = Modifier.height(12.dp)
                )
            }

            // =====================================
            // BIOGRAPHY
            // =====================================

            RegistrationField(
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
                enabled = !state.isLoading,
                testTag = "register.biography",
                minLines = 4
            )

            Text(
                text = "${biography.length}/500",
                color = RegistrationSecondaryText,
                fontSize = 12.sp,
                modifier =
                    Modifier.align(Alignment.End)
            )

            // =====================================
            // API ERROR
            // =====================================

            state.error?.let { failure ->

                Spacer(
                    modifier = Modifier.height(12.dp)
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
                modifier = Modifier.height(32.dp)
            )

            // =====================================
            // REGISTER BUTTON
            // =====================================

            RegistrationButton(
                text = stringResource(
                    Res.string.register_create_profile
                ),
                enabled =
                    !state.isLoading &&
                            !state.registrationCompleted,
                loading = state.isLoading,
                testTag = "register.submit",
                onClick = submit@{

                    passwordMismatch =
                        password != confirmPassword

                    if (passwordMismatch) {

                        return@submit
                    }

                    val hasLatitude =
                        latitudeText.isNotBlank()

                    val hasLongitude =
                        longitudeText.isNotBlank()

                    locationError =
                        hasLatitude != hasLongitude

                    if (locationError) {

                        return@submit
                    }

                    var selectedLocation:
                            GeoLocation? = null

                    if (hasLatitude && hasLongitude) {

                        val latitude =
                            latitudeText
                                .trim()
                                .replace(',', '.')
                                .toDoubleOrNull()

                        val longitude =
                            longitudeText
                                .trim()
                                .replace(',', '.')
                                .toDoubleOrNull()

                        if (
                            latitude == null ||
                            longitude == null
                        ) {

                            locationError = true

                            return@submit
                        }

                        val location =
                            GeoLocation(
                                latitude = latitude,
                                longitude = longitude
                            )

                        if (!location.isValid()) {

                            locationError = true

                            return@submit
                        }

                        selectedLocation = location
                    }

                    val data = RegisterData(
                        username = username,
                        name = name,
                        lastname = lastname,
                        email = email,
                        password = password,
                        biography = biography,
                        location = selectedLocation,
                        consoleIds = consoleIds
                    )

                    viewModel.emitEvent(
                        AuthEvent.OnRegister(data)
                    )
                }
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )
        }
    }
}

// =========================================
// REUSABLE REGISTRATION COMPONENTS
// =========================================

@Composable
private fun RegistrationProgress(
    progress: Float
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(RegistrationBorder)
    ) {

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .background(RegistrationGreen)
        )
    }
}

@Composable
private fun RegistrationField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    enabled: Boolean = true,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isError: Boolean = false
) {

    Text(
        text = label,
        fontSize = 13.sp,
        color = RegistrationSecondaryText
    )

    Spacer(
        modifier = Modifier.height(6.dp)
    )

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        isError = isError,
        shape = RoundedCornerShape(12.dp),
        visualTransformation =
            if (isPassword) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = RegistrationGreen,
            unfocusedBorderColor = RegistrationBorder,
            focusedContainerColor = RegistrationSurface,
            unfocusedContainerColor = RegistrationSurface,
            cursorColor = RegistrationGreen
        )
    )

    Spacer(
        modifier = Modifier.height(16.dp)
    )
}

@Composable
private fun RegistrationButton(
    text: String,
    enabled: Boolean,
    loading: Boolean,
    testTag: String,
    onClick: () -> Unit
) {

    val gradient = Brush.horizontalGradient(
        colors = listOf(
            RegistrationGreen,
            RegistrationPurple
        )
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(28.dp))
            .background(
                if (enabled || loading) {
                    gradient
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            RegistrationBorder,
                            RegistrationBorder
                        )
                    )
                }
            ),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor =
                Color.Transparent,
            disabledContentColor =
                RegistrationSecondaryText
        )
    ) {

        if (loading) {

            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )

        } else {

            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}
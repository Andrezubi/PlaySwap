package ucb.playswap.feature.auth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ucb.playswap.feature.auth.domain.model.ConsoleSelectionOption
import ucb.playswap.feature.auth.domain.usecase.LogoutUseCase
import ucb.playswap.feature.auth.domain.usecase.ObserveSessionTokenUseCase
import ucb.playswap.feature.auth.domain.usecase.RestoreSessionUseCase

// --- App Session ---

data class AppSessionState(
    val restored: Boolean = false,
    val token: String? = null
)

sealed interface AppSessionEvent {
    data object OnRestore : AppSessionEvent
    data object OnLogout : AppSessionEvent
}

class AppSessionViewModel(
    private val observeSessionTokenUseCase: ObserveSessionTokenUseCase,
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {
    private val mutable = MutableStateFlow(AppSessionState())
    val state = mutable.asStateFlow()

    init {
        viewModelScope.launch {
            observeSessionTokenUseCase().collect { token ->
                mutable.update { it.copy(token = token) }
            }
        }
    }

    fun onEvent(event: AppSessionEvent) {
        when (event) {
            AppSessionEvent.OnRestore -> {
                if (state.value.restored) return
                viewModelScope.launch {
                    restoreSessionUseCase()
                    mutable.update { it.copy(restored = true, token = observeSessionTokenUseCase().value) }
                }
            }
            AppSessionEvent.OnLogout -> {
                viewModelScope.launch {
                    logoutUseCase()
                }
            }
        }
    }
}

// --- Splash ---

data class SplashState(val isChecking: Boolean = true)

sealed interface SplashEvent {
    data object OnStart : SplashEvent
}

sealed interface SplashEffect {
    data object NavigateToWelcome : SplashEffect
    data object NavigateToHome : SplashEffect
}

class SplashViewModel(
    private val observeSessionTokenUseCase: ObserveSessionTokenUseCase
) : ViewModel() {
    private val mutable = MutableStateFlow(SplashState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<SplashEffect>()
    val effects = mutableEffects.asSharedFlow()

    private var started = false

    fun onEvent(event: SplashEvent) {
        when (event) {
            SplashEvent.OnStart -> {
                if (started) return
                started = true
                viewModelScope.launch {
                    delay(2000)
                    mutable.update { it.copy(isChecking = false) }
                    val effect = if (observeSessionTokenUseCase().value == null) {
                        SplashEffect.NavigateToWelcome
                    } else {
                        SplashEffect.NavigateToHome
                    }
                    mutableEffects.emit(effect)
                }
            }
        }
    }
}

// --- Welcome ---

data class WelcomeState(val isReady: Boolean = true)

sealed interface WelcomeEvent {
    data object OnGetStarted : WelcomeEvent
    data object OnSignIn : WelcomeEvent
}

sealed interface WelcomeEffect {
    data object NavigateToRegister : WelcomeEffect
    data object NavigateToLogin : WelcomeEffect
}

class WelcomeViewModel : ViewModel() {
    private val mutable = MutableStateFlow(WelcomeState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<WelcomeEffect>()
    val effects = mutableEffects.asSharedFlow()

    fun onEvent(event: WelcomeEvent) {
        viewModelScope.launch {
            when (event) {
                WelcomeEvent.OnGetStarted -> mutableEffects.emit(WelcomeEffect.NavigateToRegister)
                WelcomeEvent.OnSignIn -> mutableEffects.emit(WelcomeEffect.NavigateToLogin)
            }
        }
    }
}

// --- Console Selection ---

data class ConsoleSelectionState(
    val consoles: List<ConsoleSelectionOption> = listOf(
        ConsoleSelectionOption("PlayStation 5", true),
        ConsoleSelectionOption("PlayStation 4", true),
        ConsoleSelectionOption("Nintendo Switch", false),
        ConsoleSelectionOption("Nintendo Switch 2", false),
        ConsoleSelectionOption("Xbox One & Series", false)
    )
)

sealed interface ConsoleSelectionEvent {
    data class OnToggleConsole(val index: Int) : ConsoleSelectionEvent
    data object OnContinue : ConsoleSelectionEvent
}

sealed interface ConsoleSelectionEffect {
    data object NavigateToProfileCreation : ConsoleSelectionEffect
}

class ConsoleSelectionViewModel : ViewModel() {
    private val mutable = MutableStateFlow(ConsoleSelectionState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<ConsoleSelectionEffect>()
    val effects = mutableEffects.asSharedFlow()

    fun onEvent(event: ConsoleSelectionEvent) {
        when (event) {
            is ConsoleSelectionEvent.OnToggleConsole -> {
                mutable.update { current ->
                    val updated = current.consoles.mapIndexed { index, item ->
                        if (index == event.index) item.copy(selected = !item.selected) else item
                    }
                    current.copy(consoles = updated)
                }
            }
            ConsoleSelectionEvent.OnContinue -> {
                viewModelScope.launch {
                    mutableEffects.emit(ConsoleSelectionEffect.NavigateToProfileCreation)
                }
            }
        }
    }
}

// --- Profile Creation ---

data class ProfileCreationState(
    val username: String = "Mateo Claros",
    val location: String = "Queru Queru (Zona Norte)",
    val bio: String = "Hola! Juego principalmente en PS5. Busco intercambiar RPGs y juegos de aventura como Elden Ring y God of War."
)

sealed interface ProfileCreationEvent {
    data class OnUsernameChanged(val username: String) : ProfileCreationEvent
    data class OnLocationChanged(val location: String) : ProfileCreationEvent
    data class OnBioChanged(val bio: String) : ProfileCreationEvent
    data object OnSubmit : ProfileCreationEvent
}

sealed interface ProfileCreationEffect {
    data object NavigateToLogin : ProfileCreationEffect
}

class ProfileCreationViewModel : ViewModel() {
    private val mutable = MutableStateFlow(ProfileCreationState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<ProfileCreationEffect>()
    val effects = mutableEffects.asSharedFlow()

    fun onEvent(event: ProfileCreationEvent) {
        when (event) {
            is ProfileCreationEvent.OnUsernameChanged -> mutable.update { it.copy(username = event.username) }
            is ProfileCreationEvent.OnLocationChanged -> mutable.update { it.copy(location = event.location) }
            is ProfileCreationEvent.OnBioChanged -> mutable.update { it.copy(bio = event.bio) }
            ProfileCreationEvent.OnSubmit -> {
                viewModelScope.launch {
                    mutableEffects.emit(ProfileCreationEffect.NavigateToLogin)
                }
            }
        }
    }
}

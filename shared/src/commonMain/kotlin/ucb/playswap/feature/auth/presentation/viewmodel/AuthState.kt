package ucb.playswap.feature.auth.presentation.viewmodel

import ucb.playswap.core.network.Failure
import ucb.playswap.feature.auth.domain.model.RegisterData
import ucb.playswap.feature.auth.domain.model.RegistrationConsole

data class AuthState(
    val email: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val error: Failure? = null,
    val consoles: List<RegistrationConsole> = emptyList(),
    val selectedConsoleIds: List<Long> = emptyList(),
    val isLoadingConsoles: Boolean = false,
    val consolesLoaded: Boolean = false,
    val consoleError: Failure? = null,
    val registrationCompleted: Boolean = false
)

sealed interface AuthEvent {
    data class OnEmailChanged(val email: String) : AuthEvent
    data class OnPasswordChanged(val password: String) : AuthEvent
    data object OnTogglePasswordVisibility : AuthEvent
    data object OnSubmitLogin : AuthEvent
    data class OnLogin(val email: String, val pass: String) : AuthEvent
    data object OnNavigateToRegister : AuthEvent
    data class OnRegister(val data: RegisterData) : AuthEvent
    data object LoadConsoles : AuthEvent
    data class ToggleConsole(val consoleId: Long) : AuthEvent
    data object ClearError : AuthEvent
}

sealed interface AuthEffect {
    data object NavigateToHome : AuthEffect
    data object NavigateToRegister : AuthEffect
    data class RegistrationSuccess(val userId: Long) : AuthEffect
}

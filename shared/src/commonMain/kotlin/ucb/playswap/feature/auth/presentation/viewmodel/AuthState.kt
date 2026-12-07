package ucb.playswap.feature.auth.presentation.viewmodel

import ucb.playswap.core.network.Failure
import ucb.playswap.feature.auth.domain.model.RegisterData
import ucb.playswap.feature.auth.domain.model.RegistrationConsole

data class AuthState(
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

    data class OnLogin(
        val email: String,
        val pass: String
    ) : AuthEvent

    data class OnRegister(
        val data: RegisterData
    ) : AuthEvent

    data object LoadConsoles : AuthEvent

    data class ToggleConsole(
        val consoleId: Long
    ) : AuthEvent

    data object ClearError : AuthEvent
}
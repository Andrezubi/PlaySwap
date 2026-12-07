package ucb.playswap.feature.auth.presentation.viewmodel

import ucb.playswap.core.network.Failure

data class AuthState(
    val email: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val error: Failure? = null
)

sealed interface AuthEvent {
    data class OnEmailChanged(val email: String) : AuthEvent
    data class OnPasswordChanged(val password: String) : AuthEvent
    data object OnTogglePasswordVisibility : AuthEvent
    data object OnSubmitLogin : AuthEvent
    data class OnLogin(val email: String, val pass: String) : AuthEvent
    data object OnNavigateToRegister : AuthEvent
}

sealed interface AuthEffect {
    data object NavigateToHome : AuthEffect
    data object NavigateToRegister : AuthEffect
}

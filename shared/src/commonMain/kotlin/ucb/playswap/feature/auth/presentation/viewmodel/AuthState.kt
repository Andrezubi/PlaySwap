package ucb.playswap.feature.auth.presentation.viewmodel

import ucb.playswap.core.network.Failure

data class AuthState(val isLoading: Boolean = false, val error: Failure? = null)
sealed interface AuthEvent {
    data class OnLogin(val email: String, val pass: String) : AuthEvent
}

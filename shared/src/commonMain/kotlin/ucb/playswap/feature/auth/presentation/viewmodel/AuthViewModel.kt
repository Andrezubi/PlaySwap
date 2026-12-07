package ucb.playswap.feature.auth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.feature.auth.domain.repository.AuthRepository
import ucb.playswap.feature.auth.domain.usecase.LoginUseCase

class AuthViewModel(
    private val loginUseCase: LoginUseCase
) : ViewModel() {

    constructor(repository: AuthRepository) : this(LoginUseCase(repository))

    private val mutable = MutableStateFlow(AuthState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<AuthEffect>()
    val effects = mutableEffects.asSharedFlow()

    private val loggedIn = MutableSharedFlow<Unit>()
    val success = loggedIn.asSharedFlow()

    fun onEvent(event: AuthEvent) {
        when (event) {
            is AuthEvent.OnEmailChanged -> mutable.update { it.copy(email = event.email) }
            is AuthEvent.OnPasswordChanged -> mutable.update { it.copy(password = event.password) }
            AuthEvent.OnTogglePasswordVisibility -> mutable.update { it.copy(passwordVisible = !it.passwordVisible) }
            AuthEvent.OnSubmitLogin -> submitLogin(state.value.email, state.value.password)
            is AuthEvent.OnLogin -> submitLogin(event.email, event.pass)
            AuthEvent.OnNavigateToRegister -> viewModelScope.launch {
                mutableEffects.emit(AuthEffect.NavigateToRegister)
            }
        }
    }

    fun emitEvent(event: AuthEvent.OnLogin) {
        onEvent(event)
    }

    private fun submitLogin(email: String, pass: String) {
        if (state.value.isLoading) return
        mutable.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                loginUseCase(email, pass)
                mutable.update { it.copy(isLoading = false, error = null) }
                loggedIn.emit(Unit)
                mutableEffects.emit(AuthEffect.NavigateToHome)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.update {
                    it.copy(
                        isLoading = false,
                        error = (e as? ApiFailure)?.reason ?: Failure.Server
                    )
                }
            }
        }
    }
}

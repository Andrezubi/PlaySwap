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
import ucb.playswap.feature.auth.domain.model.RegisterData
import ucb.playswap.feature.auth.domain.repository.AuthRepository
import ucb.playswap.feature.auth.domain.usecase.GetRegistrationConsolesUseCase
import ucb.playswap.feature.auth.domain.usecase.LoginUseCase
import ucb.playswap.feature.auth.domain.usecase.RegisterUseCase

class AuthViewModel(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
    private val getRegistrationConsolesUseCase: GetRegistrationConsolesUseCase
) : ViewModel() {

    constructor(repository: AuthRepository) : this(
        LoginUseCase(repository),
        RegisterUseCase(repository),
        GetRegistrationConsolesUseCase(repository)
    )

    private val mutable = MutableStateFlow(AuthState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<AuthEffect>()
    val effects = mutableEffects.asSharedFlow()

    private val loggedIn = MutableSharedFlow<Unit>()
    val success = loggedIn.asSharedFlow()

    private val registered = MutableSharedFlow<Long>()
    val registrationSuccess = registered.asSharedFlow()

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
            is AuthEvent.OnRegister -> register(event.data)
            AuthEvent.LoadConsoles -> loadConsoles()
            is AuthEvent.ToggleConsole -> toggleConsole(event.consoleId)
            AuthEvent.ClearError -> mutable.update { it.copy(error = null) }
        }
    }

    fun emitEvent(event: AuthEvent) {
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
                        error = failureOf(e)
                    )
                }
            }
        }
    }

    private fun loadConsoles() {
        if (state.value.isLoadingConsoles) return
        mutable.update {
            it.copy(
                isLoadingConsoles = true,
                consoleError = null
            )
        }
        viewModelScope.launch {
            try {
                val consoles = getRegistrationConsolesUseCase()
                val validIds = consoles.map { it.id }.toSet()
                mutable.update { current ->
                    current.copy(
                        consoles = consoles,
                        isLoadingConsoles = false,
                        consolesLoaded = true,
                        consoleError = null,
                        selectedConsoleIds = current.selectedConsoleIds.filter { it in validIds }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.update {
                    it.copy(
                        isLoadingConsoles = false,
                        consoleError = failureOf(e)
                    )
                }
            }
        }
    }

    private fun toggleConsole(consoleId: Long) {
        mutable.update { current ->
            if (current.consoles.none { it.id == consoleId }) {
                return@update current
            }
            val selected = current.selectedConsoleIds
            val updated = if (consoleId in selected) {
                selected.filterNot { it == consoleId }
            } else {
                selected + consoleId
            }
            current.copy(selectedConsoleIds = updated)
        }
    }

    private fun register(data: RegisterData) {
        if (state.value.isLoading || state.value.registrationCompleted) {
            return
        }
        if (!isValidRegistration(data)) {
            mutable.update { it.copy(error = Failure.Validation) }
            return
        }
        mutable.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val userId = registerUseCase(data)
                mutable.update {
                    it.copy(
                        isLoading = false,
                        registrationCompleted = true
                    )
                }
                registered.emit(userId)
                mutableEffects.emit(AuthEffect.RegistrationSuccess(userId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.update {
                    it.copy(
                        isLoading = false,
                        error = failureOf(e)
                    )
                }
            }
        }
    }

    private fun isValidRegistration(data: RegisterData): Boolean {
        val username = data.username.trim()
        val name = data.name.trim()
        val lastname = data.lastname.trim()
        val email = data.email.trim()
        if (username.length !in 3..30) return false
        if (name.length !in 1..60) return false
        if (lastname.length !in 1..60) return false
        if (email.length !in 1..150) return false
        val emailPattern = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
        if (!emailPattern.matches(email)) return false
        if (data.password.isBlank() || data.password.length !in 8..512) return false
        if (data.biography.trim().length > 500) return false
        if (data.location != null && !data.location.isValid()) return false
        if (data.consoleIds.size > 100) return false
        if (data.consoleIds.any { it !in 1L..4294967295L }) return false
        return true
    }

    private fun failureOf(exception: Exception): Failure =
        (exception as? ApiFailure)?.reason ?: Failure.Server
}

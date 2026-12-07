package ucb.playswap.feature.auth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ucb.playswap.core.network.*
import ucb.playswap.feature.auth.domain.model.RegisterData
import ucb.playswap.feature.auth.domain.repository.AuthRepository

class AuthViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val mutable = MutableStateFlow(AuthState())

    val state = mutable.asStateFlow()

    // Login success event.

    private val loggedIn = MutableSharedFlow<Unit>()

    val success = loggedIn.asSharedFlow()

    // Registration success event.

    private val registered = MutableSharedFlow<Long>()

    val registrationSuccess = registered.asSharedFlow()

    // =========================================
    // EVENTS
    // =========================================

    fun emitEvent(event: AuthEvent) {

        when (event) {

            is AuthEvent.OnLogin -> {
                login(event.email, event.pass)
            }

            is AuthEvent.OnRegister -> {
                register(event.data)
            }

            AuthEvent.LoadConsoles -> {
                loadConsoles()
            }

            is AuthEvent.ToggleConsole -> {
                toggleConsole(event.consoleId)
            }

            AuthEvent.ClearError -> {
                mutable.update {
                    it.copy(error = null)
                }
            }
        }
    }

    // =========================================
    // LOGIN
    // =========================================

    private fun login(
        email: String,
        password: String
    ) {

        if (state.value.isLoading) return

        mutable.update {
            it.copy(
                isLoading = true,
                error = null
            )
        }

        viewModelScope.launch {

            try {

                if (
                    email.isBlank() ||
                    password.isBlank()
                ) {
                    throw ApiFailure(
                        Failure.Validation
                    )
                }

                repository.login(
                    email,
                    password
                )

                mutable.update {
                    it.copy(isLoading = false)
                }

                loggedIn.emit(Unit)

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

    // =========================================
    // LOAD CONSOLES
    // =========================================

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

                val consoles =
                    repository.getRegistrationConsoles()

                val validIds =
                    consoles.map { it.id }.toSet()

                mutable.update { current ->

                    current.copy(
                        consoles = consoles,
                        isLoadingConsoles = false,
                        consolesLoaded = true,
                        consoleError = null,
                        selectedConsoleIds =
                            current.selectedConsoleIds.filter {
                                it in validIds
                            }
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

    // =========================================
    // SELECT CONSOLES
    // =========================================

    private fun toggleConsole(
        consoleId: Long
    ) {

        mutable.update { current ->

            if (
                current.consoles.none {
                    it.id == consoleId
                }
            ) {
                return@update current
            }

            val selected =
                current.selectedConsoleIds

            val updated =
                if (consoleId in selected) {

                    selected.filterNot {
                        it == consoleId
                    }

                } else {

                    selected + consoleId
                }

            current.copy(
                selectedConsoleIds = updated
            )
        }
    }

    // =========================================
    // REGISTER
    // =========================================

    private fun register(data: RegisterData) {

        if (
            state.value.isLoading ||
            state.value.registrationCompleted
        ) {
            return
        }

        if (!isValidRegistration(data)) {

            mutable.update {
                it.copy(
                    error = Failure.Validation
                )
            }

            return
        }

        mutable.update {
            it.copy(
                isLoading = true,
                error = null
            )
        }

        viewModelScope.launch {

            try {

                val userId =
                    repository.register(data)

                mutable.update {
                    it.copy(
                        isLoading = false,
                        registrationCompleted = true
                    )
                }

                registered.emit(userId)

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

    // =========================================
    // VALIDATION
    // =========================================

    private fun isValidRegistration(
        data: RegisterData
    ): Boolean {

        val username = data.username.trim()

        val name = data.name.trim()

        val lastname = data.lastname.trim()

        val email = data.email.trim()

        if (username.length !in 3..30) {
            return false
        }

        if (name.length !in 1..60) {
            return false
        }

        if (lastname.length !in 1..60) {
            return false
        }

        if (email.length !in 1..150) {
            return false
        }

        val emailPattern = Regex(
            "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
        )

        if (!emailPattern.matches(email)) {
            return false
        }

        if (
            data.password.isBlank() ||
            data.password.length !in 8..512
        ) {
            return false
        }

        if (
            data.biography.trim().length > 500
        ) {
            return false
        }

        if (
            data.location != null &&
            !data.location.isValid()
        ) {
            return false
        }

        if (data.consoleIds.size > 100) {
            return false
        }

        if (
            data.consoleIds.any {
                it !in 1L..4294967295L
            }
        ) {
            return false
        }

        return true
    }

    // =========================================
    // ERROR HANDLING
    // =========================================

    private fun failureOf(
        exception: Exception
    ): Failure {

        return (exception as? ApiFailure)?.reason
            ?: Failure.Server
    }
}
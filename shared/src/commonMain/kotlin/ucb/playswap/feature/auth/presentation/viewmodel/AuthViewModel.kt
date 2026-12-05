package ucb.playswap.feature.auth.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ucb.playswap.core.network.*
import ucb.playswap.feature.auth.domain.repository.AuthRepository

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
    private val mutable = MutableStateFlow(AuthState())
    val state = mutable.asStateFlow()
    private val loggedIn = MutableSharedFlow<Unit>()
    val success = loggedIn.asSharedFlow()

    fun emitEvent(event: AuthEvent.OnLogin) {
        if (state.value.isLoading) return
        mutable.value = AuthState(isLoading = true)
        viewModelScope.launch {
            try {
                if (event.email.isBlank() || event.pass.isBlank()) throw ApiFailure(Failure.Validation)
                repository.login(event.email, event.pass)
                mutable.value = AuthState()
                loggedIn.emit(Unit)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.value = AuthState(error = (e as? ApiFailure)?.reason ?: Failure.Server) }
        }
    }
}

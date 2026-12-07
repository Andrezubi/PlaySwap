package ucb.playswap.feature.profile.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.feature.profile.domain.OwnProfile
import ucb.playswap.feature.profile.domain.ProfileRepository

data class ProfileState(val profile: OwnProfile? = null, val busy: Boolean = false, val error: Failure? = null)

class ProfileViewModel(private val repository: ProfileRepository) : ViewModel() {
    private val mutable = MutableStateFlow(ProfileState())
    val state = mutable.asStateFlow()

    fun load() {
        if (state.value.busy) return
        mutable.value = ProfileState(busy = true)
        viewModelScope.launch {
            try {
                mutable.value = ProfileState(repository.current())
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutable.value = ProfileState(error = (error as? ApiFailure)?.reason ?: Failure.Server)
            }
        }
    }
}

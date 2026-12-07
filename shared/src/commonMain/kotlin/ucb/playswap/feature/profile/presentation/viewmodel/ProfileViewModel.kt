package ucb.playswap.feature.profile.presentation.viewmodel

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
import ucb.playswap.feature.profile.domain.OwnProfile
import ucb.playswap.feature.profile.domain.ProfileRepository
import ucb.playswap.feature.profile.domain.usecase.GetOwnProfileUseCase

data class ProfileState(
    val profile: OwnProfile? = null,
    val busy: Boolean = false,
    val error: Failure? = null,
    val showHelp: Boolean = false
)

sealed interface ProfileEvent {
    data object OnLoad : ProfileEvent
    data object OnRetry : ProfileEvent
    data object OnNavigateSettings : ProfileEvent
    data object OnShowHelp : ProfileEvent
    data object OnDismissHelp : ProfileEvent
    data object OnLogout : ProfileEvent
}

sealed interface ProfileEffect {
    data object NavigateToSettings : ProfileEffect
    data object PerformLogout : ProfileEffect
}

class ProfileViewModel(
    private val getOwnProfileUseCase: GetOwnProfileUseCase
) : ViewModel() {

    constructor(repository: ProfileRepository) : this(GetOwnProfileUseCase(repository))

    private val mutable = MutableStateFlow(ProfileState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<ProfileEffect>()
    val effects = mutableEffects.asSharedFlow()

    fun onEvent(event: ProfileEvent) {
        when (event) {
            ProfileEvent.OnLoad, ProfileEvent.OnRetry -> loadProfile()
            ProfileEvent.OnNavigateSettings -> viewModelScope.launch {
                mutableEffects.emit(ProfileEffect.NavigateToSettings)
            }
            ProfileEvent.OnShowHelp -> mutable.update { it.copy(showHelp = true) }
            ProfileEvent.OnDismissHelp -> mutable.update { it.copy(showHelp = false) }
            ProfileEvent.OnLogout -> viewModelScope.launch {
                mutableEffects.emit(ProfileEffect.PerformLogout)
            }
        }
    }

    fun load() = onEvent(ProfileEvent.OnLoad)

    private fun loadProfile() {
        if (state.value.busy) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val profile = getOwnProfileUseCase()
                mutable.update { it.copy(profile = profile, busy = false, error = null) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutable.update {
                    it.copy(
                        busy = false,
                        error = (error as? ApiFailure)?.reason ?: Failure.Server
                    )
                }
            }
        }
    }
}

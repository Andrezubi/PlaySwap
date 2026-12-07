package ucb.playswap.feature.profile.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ucb.playswap.feature.profile.domain.AppTheme
import ucb.playswap.feature.profile.domain.Preferences
import ucb.playswap.feature.profile.domain.PreferencesRepository
import ucb.playswap.feature.profile.domain.usecase.ObservePreferencesUseCase
import ucb.playswap.feature.profile.domain.usecase.UpdateLanguageUseCase
import ucb.playswap.feature.profile.domain.usecase.UpdateNotificationsPreferenceUseCase
import ucb.playswap.feature.profile.domain.usecase.UpdateThemeUseCase

data class PreferencesState(
    val preferences: Preferences? = null,
    val storageError: Boolean = false
)

sealed interface PreferencesEvent {
    data class OnLanguageChange(val code: String) : PreferencesEvent
    data class OnThemeChange(val theme: AppTheme) : PreferencesEvent
    data class OnNotificationsChange(val enabled: Boolean) : PreferencesEvent
}

sealed interface PreferencesEffect {
    data object StorageFailure : PreferencesEffect
}

class PreferencesViewModel(
    observePreferencesUseCase: ObservePreferencesUseCase,
    private val updateLanguageUseCase: UpdateLanguageUseCase,
    private val updateThemeUseCase: UpdateThemeUseCase,
    private val updateNotificationsPreferenceUseCase: UpdateNotificationsPreferenceUseCase
) : ViewModel() {

    constructor(repository: PreferencesRepository) : this(
        ObservePreferencesUseCase(repository),
        UpdateLanguageUseCase(repository),
        UpdateThemeUseCase(repository),
        UpdateNotificationsPreferenceUseCase(repository)
    )

    private val failed = MutableStateFlow(false)
    val storageError = failed.asStateFlow()

    private val mutableEffects = MutableSharedFlow<PreferencesEffect>()
    val effects = mutableEffects.asSharedFlow()

    val preferences = observePreferencesUseCase().catch {
        failed.value = true
        emit(Preferences())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val mutableState = MutableStateFlow(PreferencesState())
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.collect { prefs ->
                mutableState.update { it.copy(preferences = prefs) }
            }
        }
        viewModelScope.launch {
            storageError.collect { err ->
                mutableState.update { it.copy(storageError = err) }
            }
        }
    }

    fun onEvent(event: PreferencesEvent) {
        when (event) {
            is PreferencesEvent.OnLanguageChange -> save { updateLanguageUseCase(event.code) }
            is PreferencesEvent.OnThemeChange -> save { updateThemeUseCase(event.theme) }
            is PreferencesEvent.OnNotificationsChange -> save { updateNotificationsPreferenceUseCase(event.enabled) }
        }
    }

    fun language(code: String) = onEvent(PreferencesEvent.OnLanguageChange(code))
    fun theme(theme: AppTheme) = onEvent(PreferencesEvent.OnThemeChange(theme))
    fun notifications(enabled: Boolean) = onEvent(PreferencesEvent.OnNotificationsChange(enabled))

    private fun save(change: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                change()
                failed.value = false
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed.value = true
                mutableEffects.emit(PreferencesEffect.StorageFailure)
            }
        }
    }
}

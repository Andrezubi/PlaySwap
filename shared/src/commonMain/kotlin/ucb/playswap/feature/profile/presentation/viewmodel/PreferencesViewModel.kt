package ucb.playswap.feature.profile.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ucb.playswap.feature.profile.domain.*

class PreferencesViewModel(private val repository: PreferencesRepository) : ViewModel() {
    private val failed = MutableStateFlow(false)
    val storageError = failed.asStateFlow()
    val preferences = repository.preferences.catch {
        failed.value = true
        emit(Preferences())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun language(code: String) = save { repository.language(code) }
    fun theme(theme: AppTheme) = save { repository.theme(theme) }
    fun notifications(enabled: Boolean) = save { repository.notifications(enabled) }

    private fun save(change: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                change()
                failed.value = false
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed.value = true
            }
        }
    }
}

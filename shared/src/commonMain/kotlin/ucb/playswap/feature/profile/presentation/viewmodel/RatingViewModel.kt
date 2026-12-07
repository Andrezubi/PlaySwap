package ucb.playswap.feature.profile.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RatingState(
    val comment: String = "Todo excelente, el disco está impecable y Sofía fue muy puntual en el Cine Center. ¡Recomendada!",
    val rating: Int = 4,
    val tags: List<String> = listOf("Puntual", "Juego impecable", "Amable", "Recomendado", "Buena comunicación"),
    val selectedTags: Set<String> = setOf("Puntual", "Juego impecable", "Amable", "Recomendado", "Buena comunicación")
)

sealed interface RatingEvent {
    data class OnCommentChanged(val comment: String) : RatingEvent
    data class OnTagToggled(val tag: String) : RatingEvent
    data object OnSubmit : RatingEvent
    data object OnBack : RatingEvent
}

sealed interface RatingEffect {
    data object NavigateBack : RatingEffect
    data object Submitted : RatingEffect
}

class RatingViewModel : ViewModel() {
    private val mutable = MutableStateFlow(RatingState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<RatingEffect>()
    val effects = mutableEffects.asSharedFlow()

    fun onEvent(event: RatingEvent) {
        when (event) {
            is RatingEvent.OnCommentChanged -> mutable.update { it.copy(comment = event.comment) }
            is RatingEvent.OnTagToggled -> mutable.update { current ->
                val updated = if (event.tag in current.selectedTags) {
                    current.selectedTags - event.tag
                } else {
                    current.selectedTags + event.tag
                }
                current.copy(selectedTags = updated)
            }
            RatingEvent.OnSubmit -> viewModelScope.launch {
                mutableEffects.emit(RatingEffect.Submitted)
            }
            RatingEvent.OnBack -> viewModelScope.launch {
                mutableEffects.emit(RatingEffect.NavigateBack)
            }
        }
    }
}

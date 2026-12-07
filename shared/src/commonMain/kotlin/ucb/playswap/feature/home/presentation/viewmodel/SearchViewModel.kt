package ucb.playswap.feature.home.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ucb.playswap.core.config.AppParameters
import ucb.playswap.core.config.CompiledConfig
import ucb.playswap.core.config.domain.usecase.GetAppParametersUseCase
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.feature.exchange.domain.model.Copy
import ucb.playswap.feature.exchange.domain.usecase.GetCatalogCopiesUseCase

data class SearchState(
    val query: String = "",
    val selectedFilter: String? = null,
    val busy: Boolean = false,
    val error: Failure? = null,
    val copies: List<Copy> = emptyList(),
    val parameters: AppParameters = CompiledConfig.defaults,
    val consoles: Map<String, String> = mapOf(
        "PS5" to "PlayStation 5",
        "PS4" to "PlayStation 4",
        "Xbox" to "Xbox Series X",
        "Switch" to "Nintendo Switch"
    )
)

sealed interface SearchEvent {
    data object OnLoadParameters : SearchEvent
    data object OnResume : SearchEvent
    data object OnRetry : SearchEvent
    data class OnQueryChanged(val query: String) : SearchEvent
    data class OnFilterToggled(val filter: String) : SearchEvent
    data class OnSelectCopy(val copyId: Long) : SearchEvent
}

sealed interface SearchEffect {
    data class NavigateToDetail(val gameId: String) : SearchEffect
}

class SearchViewModel(
    private val getCatalogCopiesUseCase: GetCatalogCopiesUseCase,
    private val getAppParametersUseCase: GetAppParametersUseCase
) : ViewModel() {

    private val mutable = MutableStateFlow(SearchState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<SearchEffect>()
    val effects = mutableEffects.asSharedFlow()

    private var searchJob: Job? = null
    private var configJob: Job? = null

    fun onEvent(event: SearchEvent) {
        when (event) {
            SearchEvent.OnLoadParameters -> refreshParameters()
            SearchEvent.OnResume, SearchEvent.OnRetry -> searchCatalog()
            is SearchEvent.OnQueryChanged -> {
                mutable.update { it.copy(query = event.query) }
                searchCatalog()
            }
            is SearchEvent.OnFilterToggled -> {
                mutable.update { current ->
                    val next = event.filter.takeUnless { it == current.selectedFilter }
                    current.copy(selectedFilter = next)
                }
                searchCatalog()
            }
            is SearchEvent.OnSelectCopy -> viewModelScope.launch {
                mutableEffects.emit(SearchEffect.NavigateToDetail(event.copyId.toString()))
            }
        }
    }

    private fun refreshParameters() {
        if (configJob?.isActive == true) return
        configJob = viewModelScope.launch {
            val parameters = getAppParametersUseCase()
            mutable.update { it.copy(parameters = parameters) }
        }
    }

    private fun searchCatalog() {
        searchJob?.cancel()
        val snapshot = state.value
        mutable.update { it.copy(busy = true, error = null) }
        searchJob = viewModelScope.launch {
            try {
                val copies = getCatalogCopiesUseCase(
                    mine = false,
                    query = snapshot.query,
                    console = snapshot.consoles[snapshot.selectedFilter]
                )
                mutable.update { it.copy(busy = false, copies = copies, error = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.update {
                    it.copy(
                        busy = false,
                        error = (e as? ApiFailure)?.reason ?: Failure.Server
                    )
                }
            }
        }
    }
}

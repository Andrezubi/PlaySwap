package ucb.playswap.feature.exchange.presentation.viewmodel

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
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.feature.exchange.domain.model.Comparison
import ucb.playswap.feature.exchange.domain.model.Copy
import ucb.playswap.feature.exchange.domain.model.ExchangeRow
import ucb.playswap.feature.exchange.domain.usecase.AcceptExchangeUseCase
import ucb.playswap.feature.exchange.domain.usecase.ConfirmExchangeReturnUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetCatalogCopiesUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetExchangesUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetLibraryComparisonUseCase
import ucb.playswap.feature.exchange.domain.usecase.RejectExchangeUseCase

// --- Match Detail ---

data class MatchDetailState(
    val busy: Boolean = false,
    val error: Failure? = null,
    val target: Copy? = null,
    val comparison: Comparison? = null,
    val copies: List<Copy> = emptyList(),
    val theirCopies: List<Copy> = emptyList(),
    val offered: Set<Long> = emptySet(),
    val requested: Set<Long> = emptySet()
)

sealed interface MatchDetailEvent {
    data class OnLoad(val gameId: Long) : MatchDetailEvent
    data class OnSelectOffered(val id: Long) : MatchDetailEvent
    data class OnSelectRequested(val id: Long) : MatchDetailEvent
    data object OnRequestSwap : MatchDetailEvent
    data object OnNavigateChat : MatchDetailEvent
    data object OnBack : MatchDetailEvent
}

sealed interface MatchDetailEffect {
    data object NavigateBack : MatchDetailEffect
    data class NavigateToRequestSwap(val offeredId: Long?, val requestedId: Long?) : MatchDetailEffect
    data class NavigateToChat(val peerId: Long) : MatchDetailEffect
}

class MatchDetailViewModel(
    private val getLibraryComparisonUseCase: GetLibraryComparisonUseCase,
    private val getCatalogCopiesUseCase: GetCatalogCopiesUseCase
) : ViewModel() {

    private val mutable = MutableStateFlow(MatchDetailState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<MatchDetailEffect>()
    val effects = mutableEffects.asSharedFlow()

    private var loadJob: Job? = null

    fun onEvent(event: MatchDetailEvent) {
        when (event) {
            is MatchDetailEvent.OnLoad -> load(event.gameId)
            is MatchDetailEvent.OnSelectOffered -> if (!state.value.busy) {
                mutable.update { it.copy(offered = setOf(event.id)) }
            }
            is MatchDetailEvent.OnSelectRequested -> if (!state.value.busy) {
                mutable.update { it.copy(requested = setOf(event.id)) }
            }
            MatchDetailEvent.OnRequestSwap -> viewModelScope.launch {
                val s = state.value
                mutableEffects.emit(MatchDetailEffect.NavigateToRequestSwap(s.offered.firstOrNull(), s.requested.firstOrNull()))
            }
            MatchDetailEvent.OnNavigateChat -> {
                state.value.target?.let { target ->
                    viewModelScope.launch {
                        mutableEffects.emit(MatchDetailEffect.NavigateToChat(target.ownerId))
                    }
                }
            }
            MatchDetailEvent.OnBack -> viewModelScope.launch {
                mutableEffects.emit(MatchDetailEffect.NavigateBack)
            }
        }
    }

    private fun load(gameId: Long) {
        loadJob?.cancel()
        mutable.update {
            it.copy(
                busy = true, error = null, target = null, comparison = null,
                copies = emptyList(), theirCopies = emptyList(), offered = emptySet(), requested = emptySet()
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val comparison = getLibraryComparisonUseCase(gameId)
                val own = getCatalogCopiesUseCase(mine = true)
                val theirCopies = comparison.theirCopies.ifEmpty { listOf(comparison.target) }
                mutable.update {
                    it.copy(
                        busy = false,
                        target = comparison.target,
                        comparison = comparison,
                        copies = own,
                        theirCopies = theirCopies,
                        offered = own.take(1).map(Copy::id).toSet(),
                        requested = setOf(comparison.target.id),
                        error = null
                    )
                }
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

// --- Request Sent ---

data class RequestSentState(val isReady: Boolean = true)

sealed interface RequestSentEvent {
    data object OnNavigateHome : RequestSentEvent
}

sealed interface RequestSentEffect {
    data object NavigateHome : RequestSentEffect
}

class RequestSentViewModel : ViewModel() {
    private val mutable = MutableStateFlow(RequestSentState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<RequestSentEffect>()
    val effects = mutableEffects.asSharedFlow()

    fun onEvent(event: RequestSentEvent) {
        when (event) {
            RequestSentEvent.OnNavigateHome -> viewModelScope.launch {
                mutableEffects.emit(RequestSentEffect.NavigateHome)
            }
        }
    }
}

// --- Exchanges List ---

data class ExchangesListState(
    val selectedTab: Int = 0,
    val busy: Boolean = false,
    val changingExchange: Boolean = false,
    val error: Failure? = null,
    val exchanges: List<ExchangeRow> = emptyList()
)

sealed interface ExchangesListEvent {
    data class OnResume(val counterpartId: Long?) : ExchangesListEvent
    data class OnSelectTab(val tabIndex: Int, val counterpartId: Long?) : ExchangesListEvent
    data class OnRetry(val counterpartId: Long?) : ExchangesListEvent
    data class OnAccept(val id: Long) : ExchangesListEvent
    data class OnReject(val id: Long) : ExchangesListEvent
    data class OnConfirmReturn(val id: Long) : ExchangesListEvent
    data class OnOpenExchangeChat(val exchangeId: Long) : ExchangesListEvent
    data object OnOpenConversations : ExchangesListEvent
    data object OnBack : ExchangesListEvent
}

sealed interface ExchangesListEffect {
    data class NavigateToExchangeChat(val exchangeId: Long) : ExchangesListEffect
    data object NavigateToConversations : ExchangesListEffect
    data object NavigateBack : ExchangesListEffect
}

class ExchangesListViewModel(
    private val getExchangesUseCase: GetExchangesUseCase,
    private val acceptExchangeUseCase: AcceptExchangeUseCase,
    private val rejectExchangeUseCase: RejectExchangeUseCase,
    private val confirmExchangeReturnUseCase: ConfirmExchangeReturnUseCase
) : ViewModel() {

    private val tabs = listOf("pending", "active", "history")

    private val mutable = MutableStateFlow(ExchangesListState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<ExchangesListEffect>()
    val effects = mutableEffects.asSharedFlow()

    private var readJob: Job? = null
    private var writing = false
    private var currentTab: String? = null
    private var currentCounterpartId: Long? = null

    fun onEvent(event: ExchangesListEvent) {
        when (event) {
            is ExchangesListEvent.OnResume -> loadList(tabs[state.value.selectedTab], event.counterpartId)
            is ExchangesListEvent.OnSelectTab -> {
                if (event.tabIndex in tabs.indices) {
                    mutable.update { it.copy(selectedTab = event.tabIndex) }
                    loadList(tabs[event.tabIndex], event.counterpartId)
                }
            }
            is ExchangesListEvent.OnRetry -> loadList(tabs[state.value.selectedTab], event.counterpartId)
            is ExchangesListEvent.OnAccept -> updateExchange("pending") { acceptExchangeUseCase(event.id) }
            is ExchangesListEvent.OnReject -> updateExchange("pending") { rejectExchangeUseCase(event.id) }
            is ExchangesListEvent.OnConfirmReturn -> updateExchange("active") { confirmExchangeReturnUseCase(event.id) }
            is ExchangesListEvent.OnOpenExchangeChat -> viewModelScope.launch {
                mutableEffects.emit(ExchangesListEffect.NavigateToExchangeChat(event.exchangeId))
            }
            ExchangesListEvent.OnOpenConversations -> viewModelScope.launch {
                mutableEffects.emit(ExchangesListEffect.NavigateToConversations)
            }
            ExchangesListEvent.OnBack -> viewModelScope.launch {
                mutableEffects.emit(ExchangesListEffect.NavigateBack)
            }
        }
    }

    private fun loadList(tab: String, peer: Long?) {
        if (writing) return
        readJob?.cancel()
        if (currentTab != tab || currentCounterpartId != peer) {
            mutable.update { it.copy(exchanges = emptyList()) }
        }
        currentTab = tab
        currentCounterpartId = peer
        mutable.update { it.copy(busy = true, error = null) }
        readJob = viewModelScope.launch {
            try {
                val rows = getExchangesUseCase(tab, peer)
                mutable.update { it.copy(busy = false, exchanges = rows, error = null) }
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

    private fun updateExchange(tab: String, action: suspend () -> Unit) {
        if (writing || state.value.busy) return
        writing = true
        mutable.update { it.copy(busy = true, changingExchange = true, error = null) }
        viewModelScope.launch {
            try {
                action()
                val rows = getExchangesUseCase(tab, currentCounterpartId)
                mutable.update { it.copy(busy = false, exchanges = rows, error = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.update {
                    it.copy(
                        busy = false,
                        error = (e as? ApiFailure)?.reason ?: Failure.Server
                    )
                }
            } finally {
                writing = false
                mutable.update { it.copy(changingExchange = false) }
            }
        }
    }
}

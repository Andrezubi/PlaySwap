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
import ucb.playswap.core.config.AppParameters
import ucb.playswap.core.config.CompiledConfig
import ucb.playswap.core.config.RemoteConfigRepository
import ucb.playswap.core.config.domain.usecase.GetAppParametersUseCase
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.feature.exchange.domain.model.Comparison
import ucb.playswap.feature.exchange.domain.model.Copy
import ucb.playswap.feature.exchange.domain.model.ExchangeRow
import ucb.playswap.feature.exchange.domain.model.Proposal
import ucb.playswap.feature.exchange.domain.repository.ExchangeRepository
import ucb.playswap.feature.exchange.domain.usecase.AcceptExchangeUseCase
import ucb.playswap.feature.exchange.domain.usecase.ConfirmExchangeReturnUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetCatalogCopiesUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetCurrentUserNameUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetExchangesUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetLibraryComparisonUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetMatchCopiesUseCase
import ucb.playswap.feature.exchange.domain.usecase.ProposeExchangeUseCase
import ucb.playswap.feature.exchange.domain.usecase.RejectExchangeUseCase

data class ExchangeState(
    val busy: Boolean = false,
    val changingExchange: Boolean = false,
    val error: Failure? = null,
    val copies: List<Copy> = emptyList(),
    val theirCopies: List<Copy> = emptyList(),
    val target: Copy? = null,
    val offered: Set<Long> = emptySet(),
    val requested: Set<Long> = emptySet(),
    val comparison: Comparison? = null,
    val name: String = "",
    val parameters: AppParameters = CompiledConfig.defaults,
    val days: Int = parameters.defaultDuration,
    val exchanges: List<ExchangeRow> = emptyList(),
    val showCustomDatePicker: Boolean = false
)

sealed interface ExchangeEvent {
    data object OnRefreshParameters : ExchangeEvent
    data class OnLoadCatalog(val query: String, val includeName: Boolean = false, val console: String? = null) : ExchangeEvent
    data class OnLoadMatches(val query: String = "", val includeName: Boolean = false, val console: String? = null) : ExchangeEvent
    data class OnLoadForm(
        val id: Long,
        val initialOfferedId: Long? = null,
        val initialRequestedId: Long? = null
    ) : ExchangeEvent
    data class OnToggleOffered(val id: Long) : ExchangeEvent
    data class OnSelectRequested(val id: Long) : ExchangeEvent
    data class OnSelectDuration(val days: Int) : ExchangeEvent
    data object OnOpenCustomDuration : ExchangeEvent
    data object OnDismissCustomDuration : ExchangeEvent
    data object OnSubmit : ExchangeEvent
    data class OnLoadExchanges(val tab: String, val peer: Long? = null) : ExchangeEvent
    data class OnAccept(val id: Long) : ExchangeEvent
    data class OnReject(val id: Long) : ExchangeEvent
    data class OnConfirmReturn(val id: Long) : ExchangeEvent
}

sealed interface ExchangeEffect {
    data object Submitted : ExchangeEffect
}

class ExchangeViewModel(
    private val getCatalogCopiesUseCase: GetCatalogCopiesUseCase,
    private val getMatchCopiesUseCase: GetMatchCopiesUseCase,
    private val getLibraryComparisonUseCase: GetLibraryComparisonUseCase,
    private val getCurrentUserNameUseCase: GetCurrentUserNameUseCase,
    private val proposeExchangeUseCase: ProposeExchangeUseCase,
    private val getExchangesUseCase: GetExchangesUseCase,
    private val acceptExchangeUseCase: AcceptExchangeUseCase,
    private val rejectExchangeUseCase: RejectExchangeUseCase,
    private val confirmExchangeReturnUseCase: ConfirmExchangeReturnUseCase,
    private val getAppParametersUseCase: GetAppParametersUseCase
) : ViewModel() {

    constructor(
        repository: ExchangeRepository,
        remoteConfig: RemoteConfigRepository
    ) : this(
        GetCatalogCopiesUseCase(repository),
        GetMatchCopiesUseCase(repository),
        GetLibraryComparisonUseCase(repository),
        GetCurrentUserNameUseCase(repository),
        ProposeExchangeUseCase(repository),
        GetExchangesUseCase(repository),
        AcceptExchangeUseCase(repository),
        RejectExchangeUseCase(repository),
        ConfirmExchangeReturnUseCase(repository),
        GetAppParametersUseCase(remoteConfig)
    )

    private val mutable = MutableStateFlow(ExchangeState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<ExchangeEffect>()
    val effects = mutableEffects.asSharedFlow()

    private val submitted = MutableSharedFlow<Unit>()
    val confirmation = submitted.asSharedFlow()

    private var read: Job? = null
    private var writing = false
    private var configJob: Job? = null
    private var durationChosen = false
    private var currentTab: String? = null
    private var counterpartId: Long? = null

    fun onEvent(event: ExchangeEvent) {
        when (event) {
            ExchangeEvent.OnRefreshParameters -> refreshParametersInternal()
            is ExchangeEvent.OnLoadCatalog -> catalogInternal(event.query, event.includeName, event.console)
            is ExchangeEvent.OnLoadMatches -> matchesInternal(event.query, event.includeName, event.console)
            is ExchangeEvent.OnLoadForm -> loadFormInternal(event.id, event.initialOfferedId, event.initialRequestedId)
            is ExchangeEvent.OnToggleOffered -> selectInternal(event.id)
            is ExchangeEvent.OnSelectRequested -> selectRequested(event.id)
            is ExchangeEvent.OnSelectDuration -> durationInternal(event.days)
            ExchangeEvent.OnOpenCustomDuration -> mutable.update { it.copy(showCustomDatePicker = true) }
            ExchangeEvent.OnDismissCustomDuration -> mutable.update { it.copy(showCustomDatePicker = false) }
            ExchangeEvent.OnSubmit -> submitInternal()
            is ExchangeEvent.OnLoadExchanges -> listInternal(event.tab, event.peer)
            is ExchangeEvent.OnAccept -> updateExchange("pending") { acceptExchangeUseCase(event.id) }
            is ExchangeEvent.OnReject -> updateExchange("pending") { rejectExchangeUseCase(event.id) }
            is ExchangeEvent.OnConfirmReturn -> updateExchange("active") { confirmExchangeReturnUseCase(event.id) }
        }
    }

    fun refreshParameters() = onEvent(ExchangeEvent.OnRefreshParameters)
    fun catalog(query: String, includeName: Boolean = false, console: String? = null) =
        onEvent(ExchangeEvent.OnLoadCatalog(query, includeName, console))
    fun matches(query: String = "", includeName: Boolean = false, console: String? = null) =
        onEvent(ExchangeEvent.OnLoadMatches(query, includeName, console))
    fun loadForm(id: Long, initialOfferedId: Long? = null, initialRequestedId: Long? = null) =
        onEvent(ExchangeEvent.OnLoadForm(id, initialOfferedId, initialRequestedId))
    fun select(id: Long) = onEvent(ExchangeEvent.OnToggleOffered(id))
    fun duration(days: Int) = onEvent(ExchangeEvent.OnSelectDuration(days))
    fun submit() = onEvent(ExchangeEvent.OnSubmit)
    fun list(tab: String, peer: Long? = null) = onEvent(ExchangeEvent.OnLoadExchanges(tab, peer))
    fun accept(id: Long) = onEvent(ExchangeEvent.OnAccept(id))
    fun reject(id: Long) = onEvent(ExchangeEvent.OnReject(id))
    fun confirmReturn(id: Long) = onEvent(ExchangeEvent.OnConfirmReturn(id))

    private fun refreshParametersInternal() {
        if (configJob?.isActive == true) return
        configJob = viewModelScope.launch {
            val parameters = getAppParametersUseCase()
            // Keep the settings of a form the user has already edited or submitted.
            if (!durationChosen && !writing) mutable.update {
                it.copy(parameters = parameters, days = parameters.defaultDuration)
            }
        }
    }

    private fun runLoad(block: suspend () -> Unit) {
        if (writing) return
        read?.cancel()
        mutable.update { it.copy(busy = true, error = null) }
        read = viewModelScope.launch { execute(block) }
    }

    private suspend fun execute(block: suspend () -> Unit) {
        try {
            block()
            mutable.update { it.copy(busy = false) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            mutable.update { it.copy(busy = false, error = (e as? ApiFailure)?.reason ?: Failure.Server) }
        }
    }

    private fun catalogInternal(query: String, includeName: Boolean, console: String?) = runLoad {
        val name = if (includeName) getCurrentUserNameUseCase() else state.value.name
        val copies = getCatalogCopiesUseCase(false, query, console)
        mutable.update { it.copy(copies = copies, name = name) }
    }

    private fun matchesInternal(query: String, includeName: Boolean, console: String?) = runLoad {
        val name = if (includeName) getCurrentUserNameUseCase() else state.value.name
        val copies = getMatchCopiesUseCase(query, console)
        mutable.update { it.copy(copies = copies, name = name) }
    }

    private fun loadFormInternal(
        id: Long,
        initialOfferedId: Long? = null,
        initialRequestedId: Long? = null
    ) = runLoad {
        mutable.update {
            it.copy(
                target = null, theirCopies = emptyList(), comparison = null,
                copies = emptyList(), offered = emptySet(), requested = emptySet()
            )
        }
        val comparison = getLibraryComparisonUseCase(id)
        val own = getCatalogCopiesUseCase(true)
        val theirCopies = comparison.theirCopies.ifEmpty { listOf(comparison.target) }
        val offeredId = initialOfferedId?.takeIf { candidate -> own.any { it.id == candidate } }
            ?: own.firstOrNull()?.id
        val requestedId = initialRequestedId?.takeIf { candidate -> theirCopies.any { it.id == candidate } }
            ?: comparison.target.id
        mutable.update {
            it.copy(
                target = comparison.target,
                theirCopies = theirCopies,
                comparison = comparison,
                copies = own,
                offered = offeredId?.let(::setOf) ?: emptySet(),
                requested = setOf(requestedId)
            )
        }
    }

    private fun selectInternal(id: Long) {
        if (state.value.busy) return
        mutable.update { it.copy(offered = setOf(id)) }
    }

    fun selectRequested(id: Long) {
        if (state.value.busy) return
        mutable.update { it.copy(requested = setOf(id)) }
    }

    private fun durationInternal(days: Int) {
        val form = state.value
        if (form.busy || (days !in form.parameters.durationOptions && days !in 1..form.parameters.maxCustomDuration)) return
        durationChosen = true
        mutable.update { it.copy(days = days, showCustomDatePicker = false) }
    }

    private fun write(block: suspend () -> Unit) {
        if (writing || state.value.busy) return
        writing = true
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch { try { execute(block) } finally { writing = false } }
    }

    private fun submitInternal() = write {
        val form = state.value
        val target = form.target ?: throw ApiFailure(Failure.Validation)
        val proposal = Proposal(target.ownerId, form.offered.toList(), form.requested.toList(), form.days)
        proposeExchangeUseCase(proposal)
        submitted.emit(Unit)
        mutableEffects.emit(ExchangeEffect.Submitted)
    }

    private fun listInternal(tab: String, peer: Long?) = runLoad {
        if (currentTab != tab || counterpartId != peer) mutable.update { it.copy(exchanges = emptyList()) }
        currentTab = tab
        counterpartId = peer
        val rows = getExchangesUseCase(tab, peer)
        mutable.update { it.copy(exchanges = rows) }
    }

    private fun updateExchange(tab: String, action: suspend () -> Unit) = write {
        mutable.update { it.copy(changingExchange = true) }
        try {
            action()
            val rows = getExchangesUseCase(tab, counterpartId)
            mutable.update { it.copy(exchanges = rows) }
        } finally {
            mutable.update { it.copy(changingExchange = false) }
        }
    }
}

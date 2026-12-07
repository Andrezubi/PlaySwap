package ucb.playswap.feature.exchange.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ucb.playswap.core.config.*
import ucb.playswap.core.network.*
import ucb.playswap.feature.exchange.domain.model.*
import ucb.playswap.feature.exchange.domain.repository.ExchangeRepository

data class ExchangeState(val busy: Boolean = false, val changingExchange: Boolean = false, val error: Failure? = null,
    val copies: List<Copy> = emptyList(), val theirCopies: List<Copy> = emptyList(), val target: Copy? = null,
    val offered: Set<Long> = emptySet(), val requested: Set<Long> = emptySet(),
    val comparison: Comparison? = null, val name: String = "", val parameters: AppParameters = CompiledConfig.defaults,
    val days: Int = parameters.defaultDuration, val exchanges: List<ExchangeRow> = emptyList())

class ExchangeViewModel(
    private val repository: ExchangeRepository,
    private val remoteConfig: RemoteConfigRepository
) : ViewModel() {
    private val mutable = MutableStateFlow(ExchangeState())
    val state = mutable.asStateFlow()
    private val submitted = MutableSharedFlow<Unit>()
    val confirmation = submitted.asSharedFlow()
    private var read: Job? = null
    private var writing = false
    private var configJob: Job? = null
    private var durationChosen = false

    fun refreshParameters() {
        if (configJob?.isActive == true) return
        configJob = viewModelScope.launch {
            val parameters = remoteConfig.fetch()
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

    fun catalog(query: String, includeName: Boolean = false, console: String? = null) = runLoad {
        val name = if (includeName) repository.currentName() else state.value.name
        val copies = repository.copies(false, query, console)
        mutable.update { it.copy(copies = copies, name = name) }
    }

    fun matches(query: String = "", includeName: Boolean = false, console: String? = null) = runLoad {
        val name = if (includeName) repository.currentName() else state.value.name
        val copies = repository.matches(query, console)
        mutable.update { it.copy(copies = copies, name = name) }
    }

    fun loadForm(
        id: Long,
        initialOfferedId: Long? = null,
        initialRequestedId: Long? = null
    ) = runLoad {
        mutable.update {
            it.copy(target = null, theirCopies = emptyList(), comparison = null, copies = emptyList(),
                offered = emptySet(), requested = emptySet())
        }
        val comparison = try {
            repository.comparison(id)
        } catch (e: ApiFailure) {
            if (e.reason == Failure.Missing) throw ApiFailure(Failure.Conflict)
            throw e
        }
        val own = repository.copies(true)
        val theirCopies = comparison.theirCopies.ifEmpty { listOf(comparison.target) }
        val offeredId = initialOfferedId?.takeIf { idCandidate -> own.any { it.id == idCandidate } }
            ?: own.firstOrNull()?.id
        val requestedId = initialRequestedId?.takeIf { idCandidate -> theirCopies.any { it.id == idCandidate } }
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

    fun select(id: Long) {
        if (state.value.busy) return
        mutable.update { it.copy(offered = setOf(id)) }
    }

    fun selectRequested(id: Long) {
        if (state.value.busy) return
        mutable.update { it.copy(requested = setOf(id)) }
    }

    fun duration(days: Int) {
        val form = state.value
        if (form.busy || (days !in form.parameters.durationOptions && days !in 1..form.parameters.maxCustomDuration)) return
        durationChosen = true
        mutable.update { it.copy(days = days) }
    }

    private fun write(block: suspend () -> Unit) {
        if (writing || state.value.busy) return
        writing = true
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch { try { execute(block) } finally { writing = false } }
    }

    fun submit() = write {
        val form = state.value
        val target = form.target ?: throw ApiFailure(Failure.Validation)
        val proposal = Proposal(target.ownerId, form.offered.toList(), form.requested.toList(), form.days)
        if (!proposal.valid()) throw ApiFailure(Failure.Validation)
        repository.propose(proposal)
        submitted.emit(Unit)
    }

    private var currentTab: String? = null
    private var counterpartId: Long? = null

    fun list(tab: String, peer: Long? = null) = runLoad {
        if (currentTab != tab || counterpartId != peer) mutable.update { it.copy(exchanges = emptyList()) }
        currentTab = tab
        counterpartId = peer
        val rows = repository.exchanges(tab, peer)
        mutable.update { it.copy(exchanges = rows) }
    }

    fun accept(id: Long) = updateExchange("pending") { repository.accept(id) }
    fun reject(id: Long) = updateExchange("pending") { repository.reject(id) }
    fun confirmReturn(id: Long) = updateExchange("active") { repository.confirmReturn(id) }

    private fun updateExchange(tab: String, action: suspend () -> Unit) = write {
        mutable.update { it.copy(changingExchange = true) }
        try {
            action()
            val rows = repository.exchanges(tab, counterpartId)
            mutable.update { it.copy(exchanges = rows) }
        } finally {
            mutable.update { it.copy(changingExchange = false) }
        }
    }
}

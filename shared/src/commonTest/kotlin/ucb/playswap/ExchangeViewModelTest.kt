package ucb.playswap

import ucb.playswap.core.config.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import kotlin.test.*
import ucb.playswap.core.network.*
import ucb.playswap.feature.exchange.domain.model.*
import ucb.playswap.feature.exchange.domain.repository.ExchangeRepository
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class ExchangeViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setup() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun cleanup() { Dispatchers.resetMain() }

    private class Repository : ExchangeRepository {
        val target = Copy(22, 2, "B", "Game B", "PS5")
        val own = Copy(11, 1, "A", "Game A", "PS5")
        val submissions = mutableListOf<Proposal>()
        var conflict = false
        override suspend fun copies(mine: Boolean, query: String, console: String?) = listOf(if (mine) own else target)
        override suspend fun comparison(id: Long) = Comparison(target, emptyList(), emptyList(), 0)
            override suspend fun currentName() = "A"
        override suspend fun exchanges(tab: String) = emptyList<ExchangeRow>()
        override suspend fun accept(id: Long) = Unit
        override suspend fun propose(proposal: Proposal) {
            submissions += proposal
            if (conflict) throw ApiFailure(Failure.Conflict)
        }
    }

    @Test fun successfulSubmissionUsesBothOwnersAndIgnoresDoubleTap() = runTest(dispatcher) {
        val repo = Repository()
        val vm = ExchangeViewModel(repo, CompiledConfig)
        vm.loadForm(22)
        runCurrent()
        val confirmation = async(start = CoroutineStart.UNDISPATCHED) { vm.confirmation.first() }
        vm.submit()
        vm.submit()
        assertTrue(vm.state.value.busy)
        runCurrent()
        assertEquals(Proposal(2, listOf(11), listOf(22), 14), repo.submissions.single())
        assertTrue(confirmation.isCompleted)
        assertFalse(vm.state.value.busy)
    }

    @Test fun conflictKeepsSelectionAndRetryCanSucceed() = runTest(dispatcher) {
        val repo = Repository().apply { conflict = true }
        val vm = ExchangeViewModel(repo, CompiledConfig)
        vm.loadForm(22)
        runCurrent()
        val confirmation = async(start = CoroutineStart.UNDISPATCHED) { vm.confirmation.first() }
        vm.submit()
        runCurrent()
        assertEquals(Failure.Conflict, vm.state.value.error)
        assertEquals(setOf(11L), vm.state.value.offered)
        assertFalse(confirmation.isCompleted)
        repo.conflict = false
        vm.submit()
        runCurrent()
        assertTrue(confirmation.isCompleted)
    }

    @Test fun delayedConfigPreservesAnEditedForm() = runTest(dispatcher) {
        val fetch = CompletableDeferred<AppParameters>()
        val vm = ExchangeViewModel(Repository(), RemoteConfigRepository { fetch.await() })
        vm.refreshParameters()
        runCurrent()
        vm.duration(30)
        fetch.complete(AppParameters(durationOptions = listOf(3, 21), defaultDuration = 21))
        runCurrent()
        assertEquals(30, vm.state.value.days)
        assertEquals(CompiledConfig.defaults, vm.state.value.parameters)
    }

    @Test fun proposalRequiresDistinctCopiesFromBothSidesAndValidDuration() {
        val proposal = Proposal(2, listOf(1), listOf(2), 14)
        assertTrue(proposal.valid())
        assertFalse(proposal.copy(offered = emptyList()).valid())
        assertFalse(proposal.copy(requested = listOf(1)).valid())
        assertFalse(proposal.copy(days = 91).valid())
    }
}

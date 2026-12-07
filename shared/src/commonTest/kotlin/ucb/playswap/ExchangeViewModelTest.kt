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
        val targetExtra = Copy(23, 2, "B", "Game B2", "PS4")
        val own = Copy(11, 1, "A", "Game A", "PS5")
        val ownExtra = Copy(12, 1, "A", "Game A2", "PS4")
        val submissions = mutableListOf<Proposal>()
        var conflict = false
        var matchedCopies = listOf(Copy(22, 2, "B", "Game B", "PS5", "Total"))
        override suspend fun copies(mine: Boolean, query: String, console: String?) = if (mine) listOf(own, ownExtra) else listOf(target)
        override suspend fun matches(query: String, console: String?) = matchedCopies
        override suspend fun comparison(id: Long) = Comparison(target, emptyList(), emptyList(), 0, listOf(target, targetExtra))
            override suspend fun currentName() = "A"
        override suspend fun exchanges(tab: String, counterpartId: Long?) = emptyList<ExchangeRow>()
        override suspend fun reject(id: Long) = Unit
        override suspend fun confirmReturn(id: Long) = Unit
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

    @Test fun onlyAcceptedDatedRowsShowTimeRemaining() {
        val now = kotlin.time.Instant.parse("2026-12-06T12:00:00Z")
        val row = ExchangeRow(1, "Accepted", "B", listOf("A"), listOf("B"), false, "2026-12-07T12:00:01Z")
        assertEquals(2, row.remainingDays(now))
        assertEquals(-1, row.copy(dueDate = "2026-12-06T11:59:59Z").remainingDays(now))
        assertNull(row.copy(status = "Pending").remainingDays(now))
        assertNull(row.copy(dueDate = null).remainingDays(now))
    }

    @Test fun proposalRequiresDistinctCopiesFromBothSidesAndValidDuration() {
        val proposal = Proposal(2, listOf(1), listOf(2), 14)
        assertTrue(proposal.valid())
        assertFalse(proposal.copy(offered = emptyList()).valid())
        assertFalse(proposal.copy(requested = listOf(1)).valid())
        assertFalse(proposal.copy(days = 91).valid())
    }

    @Test fun singleGameSelectionReplacesOfferedAndRequestedCopy() = runTest(dispatcher) {
        val repo = Repository()
        val vm = ExchangeViewModel(repo, CompiledConfig)
        vm.loadForm(22)
        runCurrent()
        assertEquals(setOf(11L), vm.state.value.offered)
        assertEquals(setOf(22L), vm.state.value.requested)
        assertEquals(listOf(22L, 23L), vm.state.value.theirCopies.map(Copy::id))
        vm.select(12L)
        vm.selectRequested(23L)
        assertEquals(setOf(12L), vm.state.value.offered)
        assertEquals(setOf(23L), vm.state.value.requested)
        vm.submit()
        runCurrent()
        assertEquals(Proposal(2, listOf(12L), listOf(23L), 14), repo.submissions.single())
    }

    @Test fun matchesLoadsCoincidencesOnly() = runTest(dispatcher) {
        val repo = Repository()
        val vm = ExchangeViewModel(repo, CompiledConfig)
        vm.matches(includeName = true)
        runCurrent()
        assertEquals("A", vm.state.value.name)
        assertEquals(repo.matchedCopies, vm.state.value.copies)
    }
}

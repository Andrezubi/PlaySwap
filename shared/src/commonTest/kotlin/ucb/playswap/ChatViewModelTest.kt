package ucb.playswap

import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*
import ucb.playswap.core.config.CompiledConfig
import ucb.playswap.core.network.*
import ucb.playswap.feature.chat.domain.model.*
import ucb.playswap.feature.chat.domain.repository.ChatRepository
import ucb.playswap.feature.chat.presentation.viewmodel.ChatViewModel
import ucb.playswap.feature.chat.presentation.viewmodel.ConversationsViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setup() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun cleanup() { Dispatchers.resetMain() }
    private class Repository : ChatRepository {
        val conversation = Conversation(7, 2, "B", null, 0)
        val messages = mutableListOf(ChatMessageModel(1, "hello", "2026-12-06T12:00:00Z", false, false))
        var sends = 0
        var fail = false
        var reads = 0
        var fetches = 0
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun conversations(page: Int, exchangeId: Long?) = ConversationPage(listOf(conversation), 1)
        override suspend fun conversation(id: Long) = conversation
        override suspend fun direct(userId: Long) = conversation
        override suspend fun messages(id: Long, before: Long?): MessagePage {
            fetches++
            val available = messages.filter { before == null || it.id < before }.sortedByDescending { it.id }
            return MessagePage(available.take(50), available.size > 50)
        }
        override suspend fun send(id: Long, content: String): ChatMessageModel {
            sends++
            gate?.await()
            if (fail) throw ApiFailure(Failure.Network)
            return ChatMessageModel((messages.maxOf { it.id } + 1), content.trim(), "2026-12-06T12:01:00Z", false, true).also { messages += it }
        }
        override suspend fun read(id: Long, through: Long) { reads++; messages.replaceAllRead(through) }
        private fun MutableList<ChatMessageModel>.replaceAllRead(through: Long) {
            indices.forEach { i -> if (this[i].id <= through && !this[i].isMine) this[i] = this[i].copy(isRead = true) }
        }
    }

    @Test fun sendIgnoresDoubleTapAndPreservesNewlyTypedText() = runTest(dispatcher) {
        val repo = Repository()
        val vm = ChatViewModel(repo, CompiledConfig)
        val polling = backgroundScope.launch(dispatcher) { vm.observe(peerId = 2) }
        runCurrent()
        assertEquals(1, repo.reads)
        repo.gate = CompletableDeferred()
        vm.draft("first")
        vm.send(); vm.send()
        runCurrent()
        vm.draft("second")
        repo.gate!!.complete(Unit)
        runCurrent()
        assertEquals(1, repo.sends)
        assertEquals("second", vm.state.value.draft)
        assertEquals("first", vm.state.value.messages.first().content)
        polling.cancel()
    }

    @Test fun failedSendKeepsDraftAndRetryClearsIt() = runTest(dispatcher) {
        val repo = Repository()
        val vm = ChatViewModel(repo, CompiledConfig)
        val polling = backgroundScope.launch(dispatcher) { vm.observe(peerId = 2) }
        runCurrent()
        repo.fail = true
        vm.draft("keep me"); vm.send(); runCurrent()
        assertEquals("keep me", vm.state.value.draft)
        advanceTimeBy(5000); runCurrent()
        assertEquals(Failure.Network, vm.state.value.sendError)
        assertFalse(vm.state.value.sending)
        repo.fail = false
        vm.send(); runCurrent()
        assertEquals("", vm.state.value.draft)
        assertNull(vm.state.value.sendError)
        assertEquals(2, vm.state.value.messages.size)
        polling.cancel()
    }

    @Test fun pollingCatchesMoreThanFiftyArrivalsEvenAfterOwnSendAndStopsOnCancellation() = runTest(dispatcher) {
        val repo = Repository()
        val vm = ChatViewModel(repo, CompiledConfig)
        val polling = backgroundScope.launch(dispatcher) { vm.observe(peerId = 2) }
        runCurrent()
        (2L..121L).forEach { repo.messages += ChatMessageModel(it, "incoming", "2026-12-06T12:00:00Z", false, false) }
        vm.draft("reply"); vm.send(); runCurrent()
        advanceTimeBy(5000); runCurrent()
        assertEquals(122, vm.state.value.messages.size)
        assertEquals(122, vm.state.value.messages.distinctBy { it.id }.size)
        polling.cancel(); runCurrent()
        val fetches = repo.fetches
        advanceTimeBy(20000); runCurrent()
        assertEquals(fetches, repo.fetches)
    }

    @Test fun olderHistoryUsesExclusiveCursorWithoutDuplicates() = runTest(dispatcher) {
        val repo = Repository()
        (2L..60L).forEach { repo.messages += ChatMessageModel(it, "old", "2026-12-06T12:00:00Z", false, false) }
        val vm = ChatViewModel(repo, CompiledConfig)
        val polling = backgroundScope.launch(dispatcher) { vm.observe(conversationId = 7) }
        runCurrent()
        assertEquals(50, vm.state.value.messages.size)
        assertTrue(vm.state.value.hasOlder)
        vm.older(); vm.older(); runCurrent()
        assertEquals(60, vm.state.value.messages.size)
        assertFalse(vm.state.value.hasOlder)
        polling.cancel()
    }
    @Test fun chatListRefreshKeepsLoadedPagesAndUpdatesLatestAuthor() = runTest(dispatcher) {
        val base = Repository()
        var preview = "first"
        var mine = false
        val repo = object : ChatRepository by base {
            override suspend fun conversations(page: Int, exchangeId: Long?) =
                ConversationPage(listOf(base.conversation.copy(id = page.toLong(), lastMessage = preview, lastMessageIsMine = mine)), 2)
        }
        val vm = ConversationsViewModel(repo, CompiledConfig)
        val observing = backgroundScope.launch(dispatcher) { vm.observe() }
        runCurrent()
        vm.load()
        runCurrent()
        assertEquals(listOf(1L, 2L), vm.state.value.items.map { it.id })
        preview = "reply"
        mine = true
        advanceTimeBy(5000)
        runCurrent()
        assertTrue(vm.state.value.items.all { it.lastMessage == "reply" && it.lastMessageIsMine })
        assertEquals(2, vm.state.value.items.size)
        assertFalse(vm.state.value.hasMore)
        observing.cancel()
    }

    @Test fun whitespaceAndLongMessagesCannotBeSent() {
        assertFalse(ChatRules.valid("  "))
        assertFalse(ChatRules.valid("x".repeat(4001)))
        assertTrue(ChatRules.valid("x".repeat(4000)))
    }
}

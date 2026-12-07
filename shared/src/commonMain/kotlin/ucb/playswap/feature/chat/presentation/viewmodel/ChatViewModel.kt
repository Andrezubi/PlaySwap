package ucb.playswap.feature.chat.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ucb.playswap.core.config.RemoteConfigRepository
import ucb.playswap.core.network.*
import ucb.playswap.feature.chat.domain.model.*
import ucb.playswap.feature.chat.domain.repository.ChatRepository
import ucb.playswap.feature.chat.presentation.state.*

class ChatViewModel(private val repository: ChatRepository, private val config: RemoteConfigRepository) : ViewModel() {
    private val mutable = MutableStateFlow(ChatState())
    val state = mutable.asStateFlow()
    private val events = MutableSharedFlow<ChatEffect>(extraBufferCapacity = 1)
    val effects = events.asSharedFlow()
    private val refreshLock = Mutex()
    private var lastRefreshedId: Long? = null

    fun draft(value: String) { if (value.length <= ChatRules.maxLength) mutable.update { it.copy(draft = value) } }

    // Called by repeatOnLifecycle: cancellation stops polling and in-flight refreshes in the background.
    suspend fun observe(conversationId: Long = 0, peerId: Long = 0, exchangeId: Long = 0) {
        if (state.value.conversation == null) mutable.update { it.copy(loading = true) }
        var interval = 5
        try { interval = config.fetch().chatPollSeconds.takeIf { it in 3..60 } ?: 5 }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { /* compiled default when Remote Config is unavailable */ }
        while (currentCoroutineContext().isActive) {
            try {
                if (state.value.conversation == null) {
                    mutable.update { it.copy(loading = true, error = null) }
                    val conversation = when {
                        conversationId > 0 -> repository.conversation(conversationId)
                        peerId > 0 -> repository.direct(peerId)
                        exchangeId > 0 -> repository.conversations(1, exchangeId).items.firstOrNull()
                            ?: throw ApiFailure(Failure.Missing)
                        else -> throw ApiFailure(Failure.Validation)
                    }
                    mutable.update { it.copy(conversation = conversation) }
                }
                refresh()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { fail(e) }
            finally { mutable.update { it.copy(loading = false) } }
            delay(interval * 1000L)
        }
    }

    suspend fun refresh() = refreshLock.withLock {
        val id = state.value.conversation?.id ?: return@withLock
        val previousNewest = lastRefreshedId
        val received = mutableListOf<ChatMessageModel>()
        var cursor: Long? = null
        var hasMore: Boolean
        do {
            val page = repository.messages(id, cursor)
            received += page.items
            hasMore = page.hasMore
            cursor = page.items.lastOrNull()?.id
        } while (previousNewest != null && hasMore && cursor != null && cursor > previousNewest)
        merge(received)
        lastRefreshedId = received.firstOrNull()?.id ?: previousNewest
        mutable.update { it.copy(hasOlder = if (previousNewest == null) hasMore else it.hasOlder, error = null) }
        markLoadedRead(id)
    }

    fun older() {
        val snapshot = state.value
        val id = snapshot.conversation?.id ?: return
        val cursor = snapshot.messages.lastOrNull()?.id ?: return
        if (snapshot.loadingHistory || !snapshot.hasOlder) return
        mutable.update { it.copy(loadingHistory = true, error = null) }
        viewModelScope.launch {
            try {
                refreshLock.withLock {
                    val page = repository.messages(id, cursor)
                    merge(page.items)
                    mutable.update { it.copy(hasOlder = page.hasMore) }
                    markLoadedRead(id)
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { fail(e) }
            finally { mutable.update { it.copy(loadingHistory = false) } }
        }
    }

    fun send() {
        val snapshot = state.value
        val id = snapshot.conversation?.id ?: return
        if (snapshot.sending || !ChatRules.valid(snapshot.draft)) return
        mutable.update { it.copy(sending = true, sendError = null) }
        viewModelScope.launch {
            try {
                val message = repository.send(id, snapshot.draft)
                merge(listOf(message))
                mutable.update { it.copy(draft = if (it.draft == snapshot.draft) "" else it.draft) }
                events.emit(ChatEffect.Sent)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(sendError = (e as? ApiFailure)?.reason ?: Failure.Server) } }
            finally { mutable.update { it.copy(sending = false) } }
        }
    }

    private suspend fun markLoadedRead(id: Long) {
        val messages = state.value.messages
        if (messages.none { !it.isMine && !it.isRead }) return
        val through = messages.first().id
        repository.read(id, through)
        mutable.update { it.copy(messages = it.messages.map { m ->
            if (!m.isMine && m.id <= through) m.copy(isRead = true) else m
        }) }
    }
    private fun merge(items: List<ChatMessageModel>) { mutable.update {
        it.copy(messages = (items + it.messages).distinctBy { m -> m.id }.sortedByDescending { m -> m.id })
    } }
    private fun fail(e: Exception) { mutable.update { it.copy(error = (e as? ApiFailure)?.reason ?: Failure.Server) } }
}

class ConversationsViewModel(
    private val repository: ChatRepository,
    private val config: RemoteConfigRepository
) : ViewModel() {
    private val mutable = MutableStateFlow(ConversationsState())
    val state = mutable.asStateFlow()
    private val listLock = Mutex()

    suspend fun observe() {
        refresh(reset = true, showProgress = state.value.items.isEmpty())
        val interval = config.fetch().chatPollSeconds.coerceIn(3, 60)
        while (currentCoroutineContext().isActive) {
            delay(interval * 1000L)
            refresh(reset = true, showProgress = false)
        }
    }

    fun load(reset: Boolean = false) {
        if (listLock.isLocked) return
        viewModelScope.launch { refresh(reset, showProgress = true) }
    }

    private suspend fun refresh(reset: Boolean, showProgress: Boolean) = listLock.withLock {
        val previous = state.value
        if (!reset && !previous.hasMore) return@withLock
        mutable.update { it.copy(busy = showProgress) }
        try {
            var number = if (reset) 1 else previous.page
            val lastPage = if (reset) maxOf(1, previous.page - 1) else number
            val items = (if (reset) emptyList() else previous.items).associateByTo(linkedMapOf()) { it.id }
            var hasMore: Boolean
            do {
                val page = repository.conversations(number++)
                page.items.forEach { items[it.id] = it }
                hasMore = page.items.isNotEmpty() && items.size < page.totalCount
            } while (number <= lastPage && hasMore)
            mutable.update { it.copy(items = items.values.toList(), page = number, hasMore = hasMore, error = null) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            mutable.update { it.copy(error = (e as? ApiFailure)?.reason ?: Failure.Server) }
        } finally {
            mutable.update { it.copy(busy = false) }
        }
    }
}

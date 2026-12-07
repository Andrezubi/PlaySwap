package ucb.playswap.feature.chat.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ucb.playswap.core.config.RemoteConfigRepository
import ucb.playswap.core.config.domain.usecase.GetAppParametersUseCase
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.feature.chat.domain.model.ChatMessageModel
import ucb.playswap.feature.chat.domain.model.ChatRules
import ucb.playswap.feature.chat.domain.repository.ChatRepository
import ucb.playswap.feature.chat.domain.usecase.GetConversationUseCase
import ucb.playswap.feature.chat.domain.usecase.GetConversationsPageUseCase
import ucb.playswap.feature.chat.domain.usecase.GetMessagesPageUseCase
import ucb.playswap.feature.chat.domain.usecase.GetOrCreateDirectConversationUseCase
import ucb.playswap.feature.chat.domain.usecase.MarkConversationReadUseCase
import ucb.playswap.feature.chat.domain.usecase.SendMessageUseCase
import ucb.playswap.feature.chat.presentation.state.ChatEffect
import ucb.playswap.feature.chat.presentation.state.ChatEvent
import ucb.playswap.feature.chat.presentation.state.ChatState
import ucb.playswap.feature.chat.presentation.state.ConversationsEffect
import ucb.playswap.feature.chat.presentation.state.ConversationsEvent
import ucb.playswap.feature.chat.presentation.state.ConversationsState

class ChatViewModel(
    private val getConversationsPageUseCase: GetConversationsPageUseCase,
    private val getConversationUseCase: GetConversationUseCase,
    private val getOrCreateDirectConversationUseCase: GetOrCreateDirectConversationUseCase,
    private val getMessagesPageUseCase: GetMessagesPageUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val markConversationReadUseCase: MarkConversationReadUseCase,
    private val getAppParametersUseCase: GetAppParametersUseCase
) : ViewModel() {

    constructor(
        repository: ChatRepository,
        config: RemoteConfigRepository
    ) : this(
        GetConversationsPageUseCase(repository),
        GetConversationUseCase(repository),
        GetOrCreateDirectConversationUseCase(repository),
        GetMessagesPageUseCase(repository),
        SendMessageUseCase(repository),
        MarkConversationReadUseCase(repository),
        GetAppParametersUseCase(config)
    )

    private val mutable = MutableStateFlow(ChatState())
    val state = mutable.asStateFlow()

    private val events = MutableSharedFlow<ChatEffect>(extraBufferCapacity = 1)
    val effects = events.asSharedFlow()

    private val refreshLock = Mutex()
    private var lastRefreshedId: Long? = null

    fun onEvent(event: ChatEvent) {
        when (event) {
            is ChatEvent.OnDraftChanged -> draftInternal(event.value)
            ChatEvent.OnSend -> sendInternal()
            ChatEvent.OnLoadOlder -> olderInternal()
            is ChatEvent.OnRelatedExchanges -> viewModelScope.launch {
                events.emit(ChatEffect.NavigateToRelatedExchanges(event.counterpartId))
            }
            ChatEvent.OnBack -> viewModelScope.launch {
                events.emit(ChatEffect.NavigateBack)
            }
        }
    }

    fun draft(value: String) = onEvent(ChatEvent.OnDraftChanged(value))
    fun send() = onEvent(ChatEvent.OnSend)
    fun older() = onEvent(ChatEvent.OnLoadOlder)

    private fun draftInternal(value: String) {
        if (value.length <= ChatRules.maxLength) mutable.update { it.copy(draft = value) }
    }

    // Called by repeatOnLifecycle: cancellation stops polling and in-flight refreshes in the background.
    suspend fun observe(conversationId: Long = 0, peerId: Long = 0, exchangeId: Long = 0) {
        if (state.value.conversation == null) mutable.update { it.copy(loading = true) }
        var interval = 5
        try {
            interval = getAppParametersUseCase().chatPollSeconds.takeIf { it in 3..60 } ?: 5
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            /* compiled default when Remote Config is unavailable */
        }
        while (currentCoroutineContext().isActive) {
            try {
                if (state.value.conversation == null) {
                    mutable.update { it.copy(loading = true, error = null) }
                    val conversation = when {
                        conversationId > 0 -> getConversationUseCase(conversationId)
                        peerId > 0 -> getOrCreateDirectConversationUseCase(peerId)
                        exchangeId > 0 -> getConversationsPageUseCase(1, exchangeId).items.firstOrNull()
                            ?: throw ApiFailure(Failure.Missing)
                        else -> throw ApiFailure(Failure.Validation)
                    }
                    mutable.update { it.copy(conversation = conversation) }
                }
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            } finally {
                mutable.update { it.copy(loading = false) }
            }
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
            val page = getMessagesPageUseCase(id, cursor)
            received += page.items
            hasMore = page.hasMore
            cursor = page.items.lastOrNull()?.id
        } while (previousNewest != null && hasMore && cursor != null && cursor > previousNewest)
        merge(received)
        lastRefreshedId = received.firstOrNull()?.id ?: previousNewest
        mutable.update { it.copy(hasOlder = if (previousNewest == null) hasMore else it.hasOlder, error = null) }
        markLoadedRead(id)
    }

    private fun olderInternal() {
        val snapshot = state.value
        val id = snapshot.conversation?.id ?: return
        val cursor = snapshot.messages.lastOrNull()?.id ?: return
        if (snapshot.loadingHistory || !snapshot.hasOlder) return
        mutable.update { it.copy(loadingHistory = true, error = null) }
        viewModelScope.launch {
            try {
                refreshLock.withLock {
                    val page = getMessagesPageUseCase(id, cursor)
                    merge(page.items)
                    mutable.update { it.copy(hasOlder = page.hasMore) }
                    markLoadedRead(id)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            } finally {
                mutable.update { it.copy(loadingHistory = false) }
            }
        }
    }

    private fun sendInternal() {
        val snapshot = state.value
        val id = snapshot.conversation?.id ?: return
        if (snapshot.sending || !ChatRules.valid(snapshot.draft)) return
        mutable.update { it.copy(sending = true, sendError = null) }
        viewModelScope.launch {
            try {
                val message = sendMessageUseCase(id, snapshot.draft)
                merge(listOf(message))
                mutable.update { it.copy(draft = if (it.draft == snapshot.draft) "" else it.draft) }
                events.emit(ChatEffect.Sent)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.update { it.copy(sendError = (e as? ApiFailure)?.reason ?: Failure.Server) }
            } finally {
                mutable.update { it.copy(sending = false) }
            }
        }
    }

    private suspend fun markLoadedRead(id: Long) {
        val messages = state.value.messages
        if (messages.none { !it.isMine && !it.isRead }) return
        val through = messages.first().id
        markConversationReadUseCase(id, through)
        mutable.update {
            it.copy(
                messages = it.messages.map { m ->
                    if (!m.isMine && m.id <= through) m.copy(isRead = true) else m
                }
            )
        }
    }

    private fun merge(items: List<ChatMessageModel>) {
        mutable.update {
            it.copy(messages = (items + it.messages).distinctBy { m -> m.id }.sortedByDescending { m -> m.id })
        }
    }

    private fun fail(e: Exception) {
        mutable.update { it.copy(error = (e as? ApiFailure)?.reason ?: Failure.Server) }
    }
}

class ConversationsViewModel(
    private val getConversationsPageUseCase: GetConversationsPageUseCase,
    private val getAppParametersUseCase: GetAppParametersUseCase
) : ViewModel() {

    constructor(
        repository: ChatRepository,
        config: RemoteConfigRepository
    ) : this(
        GetConversationsPageUseCase(repository),
        GetAppParametersUseCase(config)
    )

    private val mutable = MutableStateFlow(ConversationsState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<ConversationsEffect>()
    val effects = mutableEffects.asSharedFlow()

    private val listLock = Mutex()

    fun onEvent(event: ConversationsEvent) {
        when (event) {
            is ConversationsEvent.OnLoad -> loadInternal(event.reset)
            is ConversationsEvent.OnOpenConversation -> viewModelScope.launch {
                mutableEffects.emit(ConversationsEffect.NavigateToConversation(event.id))
            }
            ConversationsEvent.OnNewChat -> viewModelScope.launch {
                mutableEffects.emit(ConversationsEffect.NavigateToNewChat)
            }
            ConversationsEvent.OnBack -> viewModelScope.launch {
                mutableEffects.emit(ConversationsEffect.NavigateBack)
            }
        }
    }

    suspend fun observe() {
        refresh(reset = true, showProgress = state.value.items.isEmpty())
        val interval = getAppParametersUseCase().chatPollSeconds.coerceIn(3, 60)
        while (currentCoroutineContext().isActive) {
            delay(interval * 1000L)
            refresh(reset = true, showProgress = false)
        }
    }

    fun load(reset: Boolean = false) = onEvent(ConversationsEvent.OnLoad(reset))

    private fun loadInternal(reset: Boolean) {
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
                val page = getConversationsPageUseCase(number++)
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

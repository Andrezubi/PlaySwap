package ucb.playswap.feature.notification.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.feature.notification.domain.NotificationItem
import ucb.playswap.feature.notification.domain.NotificationRepository
import ucb.playswap.feature.notification.domain.usecase.GetNotificationsPageUseCase
import ucb.playswap.feature.notification.domain.usecase.MarkNotificationReadUseCase

class NotificationViewModel(
    private val getNotificationsPageUseCase: GetNotificationsPageUseCase,
    private val markNotificationReadUseCase: MarkNotificationReadUseCase
) : ViewModel() {

    constructor(repository: NotificationRepository) : this(
        GetNotificationsPageUseCase(repository),
        MarkNotificationReadUseCase(repository)
    )

    private val mutable = MutableStateFlow(NotificationState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<NotificationEffect>()
    val effects = mutableEffects.asSharedFlow()

    fun onEvent(event: NotificationEvent) {
        when (event) {
            NotificationEvent.OnLoadMore -> loadMoreInternal()
            is NotificationEvent.OnMarkRead -> markReadInternal(event.id)
            is NotificationEvent.OnNotificationClicked -> openNotification(event.item)
        }
    }

    fun loadMore() = onEvent(NotificationEvent.OnLoadMore)
    fun markRead(id: Long) = onEvent(NotificationEvent.OnMarkRead(id))

    private fun openNotification(item: NotificationItem) {
        if (item.type == "NewMessage") {
            item.referenceId?.let { id ->
                viewModelScope.launch {
                    mutableEffects.emit(NotificationEffect.OpenConversation(id))
                }
            }
        }
    }

    private fun loadMoreInternal() = execute {
        val previous = state.value
        if (previous.hasMore) {
            val page = getNotificationsPageUseCase(previous.nextPage)
            val items = (previous.items + page.items).distinctBy { it.id }
            mutable.update {
                it.copy(
                    items = items,
                    nextPage = it.nextPage + 1,
                    hasMore = page.items.isNotEmpty() && items.size < page.totalCount
                )
            }
        }
    }

    private fun markReadInternal(id: Long) = execute {
        markNotificationReadUseCase(id)
        mutable.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.id == id) item.copy(read = true) else item
                }
            )
        }
    }

    private fun execute(action: suspend () -> Unit) {
        if (state.value.busy) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutable.update { it.copy(error = (error as? ApiFailure)?.reason ?: Failure.Server) }
            } finally {
                mutable.update { it.copy(busy = false) }
            }
        }
    }
}

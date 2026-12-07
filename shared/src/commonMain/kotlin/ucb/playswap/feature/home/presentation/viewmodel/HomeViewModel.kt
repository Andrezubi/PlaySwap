package ucb.playswap.feature.home.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.feature.exchange.domain.model.Copy
import ucb.playswap.feature.exchange.domain.usecase.GetCatalogCopiesUseCase
import ucb.playswap.feature.exchange.domain.usecase.GetCurrentUserNameUseCase
import ucb.playswap.feature.notification.domain.usecase.GetUnreadNotificationsCountUseCase

data class HomeState(
    val busy: Boolean = false,
    val error: Failure? = null,
    val copies: List<Copy> = emptyList(),
    val name: String = "",
    val hasUnread: Boolean = false
)

sealed interface HomeEvent {
    data object OnLoad : HomeEvent
    data object OnRetry : HomeEvent
    data object OnOpenNotifications : HomeEvent
    data class OnSelectCopy(val copyId: Long) : HomeEvent
}

sealed interface HomeEffect {
    data object NavigateToNotifications : HomeEffect
    data class NavigateToDetail(val gameId: String) : HomeEffect
}

class HomeViewModel(
    private val getCatalogCopiesUseCase: GetCatalogCopiesUseCase,
    private val getCurrentUserNameUseCase: GetCurrentUserNameUseCase,
    private val getUnreadNotificationsCountUseCase: GetUnreadNotificationsCountUseCase
) : ViewModel() {

    private val mutable = MutableStateFlow(HomeState())
    val state = mutable.asStateFlow()

    private val mutableEffects = MutableSharedFlow<HomeEffect>()
    val effects = mutableEffects.asSharedFlow()

    private var loadJob: Job? = null

    fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.OnLoad, HomeEvent.OnRetry -> loadFeed()
            HomeEvent.OnOpenNotifications -> viewModelScope.launch {
                mutableEffects.emit(HomeEffect.NavigateToNotifications)
            }
            is HomeEvent.OnSelectCopy -> viewModelScope.launch {
                mutableEffects.emit(HomeEffect.NavigateToDetail(event.copyId.toString()))
            }
        }
    }

    suspend fun pollUnreadNotifications() {
        while (currentCoroutineContext().isActive) {
            try {
                val unread = getUnreadNotificationsCountUseCase() > 0
                mutable.update { it.copy(hasUnread = unread) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Retain the last known count until the API is reachable again.
            }
            delay(15_000)
        }
    }

    private fun loadFeed() {
        loadJob?.cancel()
        mutable.update { it.copy(busy = true, error = null) }
        loadJob = viewModelScope.launch {
            try {
                val name = getCurrentUserNameUseCase()
                val copies = getCatalogCopiesUseCase(mine = false, query = "", console = null)
                mutable.update { it.copy(busy = false, copies = copies, name = name, error = null) }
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

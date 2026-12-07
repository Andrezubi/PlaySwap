package ucb.playswap.feature.game.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.feature.game.domain.repository.GameLibraryRepository
import ucb.playswap.feature.game.domain.usecase.GetOwnedCopiesUseCase
import ucb.playswap.feature.game.domain.usecase.GetWishlistUseCase
import ucb.playswap.feature.game.domain.usecase.RemoveFromWishlistUseCase
import ucb.playswap.feature.game.domain.usecase.RemoveOwnedCopyUseCase
import ucb.playswap.feature.game.presentation.state.MyGamesEffect
import ucb.playswap.feature.game.presentation.state.MyGamesEvent
import ucb.playswap.feature.game.presentation.state.MyGamesState

class MyGamesViewModel(
    private val getOwnedCopiesUseCase: GetOwnedCopiesUseCase,
    private val getWishlistUseCase: GetWishlistUseCase,
    private val removeOwnedCopyUseCase: RemoveOwnedCopyUseCase,
    private val removeFromWishlistUseCase: RemoveFromWishlistUseCase
) : ViewModel() {

    constructor(repository: GameLibraryRepository) : this(
        GetOwnedCopiesUseCase(repository),
        GetWishlistUseCase(repository),
        RemoveOwnedCopyUseCase(repository),
        RemoveFromWishlistUseCase(repository)
    )

    private val mutableState = MutableStateFlow(MyGamesState())
    val state = mutableState.asStateFlow()

    private val mutableEffects = MutableSharedFlow<MyGamesEffect>()
    val effects = mutableEffects.asSharedFlow()

    fun onEvent(event: MyGamesEvent) {
        when (event) {
            MyGamesEvent.OnLoad, MyGamesEvent.OnRetry -> loadInternal()
            is MyGamesEvent.OnSelectTab -> {
                if (event.tab in 0..1) {
                    mutableState.update { it.copy(selectedTab = event.tab) }
                }
            }
            is MyGamesEvent.OnRemoveCopy -> removeCopyInternal(event.copyId)
            is MyGamesEvent.OnRemoveFromWishlist -> removeFromWishlistInternal(event.gameId)
            MyGamesEvent.OnAddNewGame -> {
                val target = if (mutableState.value.selectedTab == 0) "owned" else "wishlist"
                viewModelScope.launch {
                    mutableEffects.emit(MyGamesEffect.NavigateToAddGame(target))
                }
            }
        }
    }

    fun selectTab(tab: Int) = onEvent(MyGamesEvent.OnSelectTab(tab))
    fun load() = onEvent(MyGamesEvent.OnLoad)
    fun removeCopy(copyId: Long) = onEvent(MyGamesEvent.OnRemoveCopy(copyId))
    fun removeFromWishlist(gameId: Long) = onEvent(MyGamesEvent.OnRemoveFromWishlist(gameId))

    private fun loadInternal() {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val (copies, wish) = coroutineScope {
                    val copiesDeferred = async { getOwnedCopiesUseCase() }
                    val wishDeferred = async { getWishlistUseCase() }
                    copiesDeferred.await() to wishDeferred.await()
                }
                mutableState.update {
                    it.copy(
                        busy = false,
                        ownedCopies = copies,
                        wishlist = wish,
                        error = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val failure = (e as? ApiFailure)?.reason ?: Failure.Server
                mutableState.update { it.copy(busy = false, error = failure) }
            }
        }
    }

    private fun removeCopyInternal(copyId: Long) {
        val current = mutableState.value
        if (current.removingCopyId != null) return
        mutableState.update { it.copy(removingCopyId = copyId) }
        viewModelScope.launch {
            try {
                removeOwnedCopyUseCase(copyId)
                mutableState.update { state ->
                    state.copy(
                        removingCopyId = null,
                        ownedCopies = state.ownedCopies.filterNot { it.id == copyId }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val failure = (e as? ApiFailure)?.reason ?: Failure.Server
                mutableState.update { it.copy(removingCopyId = null) }
                mutableEffects.emit(MyGamesEffect.ShowError(failure))
            }
        }
    }

    private fun removeFromWishlistInternal(gameId: Long) {
        val current = mutableState.value
        if (current.removingWishlistGameId != null) return
        mutableState.update { it.copy(removingWishlistGameId = gameId) }
        viewModelScope.launch {
            try {
                removeFromWishlistUseCase(gameId)
                mutableState.update { state ->
                    state.copy(
                        removingWishlistGameId = null,
                        wishlist = state.wishlist.filterNot { it.gameId == gameId }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val failure = (e as? ApiFailure)?.reason ?: Failure.Server
                mutableState.update { it.copy(removingWishlistGameId = null) }
                mutableEffects.emit(MyGamesEffect.ShowError(failure))
            }
        }
    }
}

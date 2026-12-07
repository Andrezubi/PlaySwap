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
import ucb.playswap.feature.game.presentation.state.MyGamesEffect
import ucb.playswap.feature.game.presentation.state.MyGamesState

class MyGamesViewModel(
    private val repository: GameLibraryRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(MyGamesState())
    val state = mutableState.asStateFlow()

    private val mutableEffects = MutableSharedFlow<MyGamesEffect>()
    val effects = mutableEffects.asSharedFlow()

    fun selectTab(tab: Int) {
        if (tab in 0..1) {
            mutableState.update { it.copy(selectedTab = tab) }
        }
    }

    fun load() {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val (copies, wish) = coroutineScope {
                    val copiesDeferred = async { repository.ownedCopies() }
                    val wishDeferred = async { repository.wishlist() }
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

    fun removeCopy(copyId: Long) {
        val current = mutableState.value
        if (current.removingCopyId != null) return
        mutableState.update { it.copy(removingCopyId = copyId) }
        viewModelScope.launch {
            try {
                repository.removeOwnedCopy(copyId)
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

    fun removeFromWishlist(gameId: Long) {
        val current = mutableState.value
        if (current.removingWishlistGameId != null) return
        mutableState.update { it.copy(removingWishlistGameId = gameId) }
        viewModelScope.launch {
            try {
                repository.removeFromWishlist(gameId)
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

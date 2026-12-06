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
import ucb.playswap.feature.game.domain.model.AddGameTarget
import ucb.playswap.feature.game.domain.model.CatalogGame
import ucb.playswap.feature.game.domain.model.CatalogOrganizer
import ucb.playswap.feature.game.domain.model.ConsoleRef
import ucb.playswap.feature.game.domain.model.GameCondition
import ucb.playswap.feature.game.domain.repository.GameLibraryRepository
import ucb.playswap.feature.game.presentation.state.AddGameEffect
import ucb.playswap.feature.game.presentation.state.AddGameState
import ucb.playswap.feature.game.presentation.state.PendingCopyDialog

class AddGameViewModel(
    private val repository: GameLibraryRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(AddGameState())
    val state = mutableState.asStateFlow()

    private val mutableEffects = MutableSharedFlow<AddGameEffect>()
    val effects = mutableEffects.asSharedFlow()

    fun load(target: AddGameTarget) {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(target = target, busy = true, error = null) }
        viewModelScope.launch {
            try {
                val (consoles, games, wishlist, owned) = coroutineScope {
                    val c = async { repository.consoles() }
                    val g = async { repository.games() }
                    val w = async { repository.wishlist() }
                    val o = async { repository.ownedCopies() }
                    Quad(c.await(), g.await(), w.await(), o.await())
                }
                mutableState.update { current ->
                    current.copy(
                        busy = false,
                        consoles = consoles,
                        allGames = games,
                        wishlistedGameIds = wishlist.map { it.gameId }.toSet(),
                        ownedGameConsolePairs = owned.map { it.gameId to it.consoleId }.toSet(),
                        sections = CatalogOrganizer.organizeByConsole(
                            consoles = consoles,
                            games = games,
                            query = current.searchQuery,
                            selectedConsoleId = current.selectedConsoleId
                        ),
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

    fun onSearchQueryChange(query: String) {
        mutableState.update { current ->
            current.copy(
                searchQuery = query,
                sections = CatalogOrganizer.organizeByConsole(
                    consoles = current.consoles,
                    games = current.allGames,
                    query = query,
                    selectedConsoleId = current.selectedConsoleId
                )
            )
        }
    }

    fun onConsoleFilterChange(consoleId: Long?) {
        mutableState.update { current ->
            current.copy(
                selectedConsoleId = consoleId,
                sections = CatalogOrganizer.organizeByConsole(
                    consoles = current.consoles,
                    games = current.allGames,
                    query = current.searchQuery,
                    selectedConsoleId = consoleId
                )
            )
        }
    }

    fun onAddToWishlist(gameId: Long) {
        val current = mutableState.value
        if (current.submitting || gameId in current.wishlistedGameIds) return
        mutableState.update { it.copy(submitting = true) }
        viewModelScope.launch {
            try {
                repository.addToWishlist(gameId)
                mutableState.update {
                    it.copy(
                        submitting = false,
                        wishlistedGameIds = it.wishlistedGameIds + gameId
                    )
                }
                mutableEffects.emit(AddGameEffect.AddedAndBack)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val failure = (e as? ApiFailure)?.reason ?: Failure.Server
                mutableState.update { it.copy(submitting = false) }
                mutableEffects.emit(AddGameEffect.ShowError(failure))
            }
        }
    }

    fun onStartAddOwned(game: CatalogGame, console: ConsoleRef) {
        if (mutableState.value.submitting) return
        mutableState.update {
            it.copy(pendingCopyDialog = PendingCopyDialog(game = game, console = console))
        }
    }

    fun onConditionSelected(condition: GameCondition) {
        mutableState.update { current ->
            current.copy(pendingCopyDialog = current.pendingCopyDialog?.copy(condition = condition))
        }
    }

    fun onEditionNameChanged(edition: String) {
        if (edition.length <= 100) {
            mutableState.update { current ->
                current.copy(pendingCopyDialog = current.pendingCopyDialog?.copy(editionName = edition))
            }
        }
    }

    fun onDismissOwnedDialog() {
        mutableState.update { it.copy(pendingCopyDialog = null) }
    }

    fun onConfirmAddOwned() {
        val current = mutableState.value
        val dialog = current.pendingCopyDialog ?: return
        if (current.submitting) return
        mutableState.update { it.copy(submitting = true) }
        viewModelScope.launch {
            try {
                repository.addOwnedCopy(
                    gameId = dialog.game.id,
                    consoleId = dialog.console.id,
                    condition = dialog.condition,
                    editionName = dialog.editionName
                )
                mutableState.update {
                    it.copy(
                        submitting = false,
                        pendingCopyDialog = null,
                        ownedGameConsolePairs = it.ownedGameConsolePairs + (dialog.game.id to dialog.console.id)
                    )
                }
                mutableEffects.emit(AddGameEffect.AddedAndBack)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val failure = (e as? ApiFailure)?.reason ?: Failure.Server
                mutableState.update { it.copy(submitting = false, pendingCopyDialog = null) }
                mutableEffects.emit(AddGameEffect.ShowError(failure))
            }
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}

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
import ucb.playswap.feature.game.domain.usecase.AddOwnedCopyUseCase
import ucb.playswap.feature.game.domain.usecase.AddToWishlistUseCase
import ucb.playswap.feature.game.domain.usecase.GetCatalogGamesUseCase
import ucb.playswap.feature.game.domain.usecase.GetConsolesUseCase
import ucb.playswap.feature.game.domain.usecase.GetOwnedCopiesUseCase
import ucb.playswap.feature.game.domain.usecase.GetWishlistUseCase
import ucb.playswap.feature.game.presentation.state.AddGameEffect
import ucb.playswap.feature.game.presentation.state.AddGameEvent
import ucb.playswap.feature.game.presentation.state.AddGameState
import ucb.playswap.feature.game.presentation.state.PendingCopyDialog

class AddGameViewModel(
    private val getConsolesUseCase: GetConsolesUseCase,
    private val getCatalogGamesUseCase: GetCatalogGamesUseCase,
    private val getWishlistUseCase: GetWishlistUseCase,
    private val getOwnedCopiesUseCase: GetOwnedCopiesUseCase,
    private val addToWishlistUseCase: AddToWishlistUseCase,
    private val addOwnedCopyUseCase: AddOwnedCopyUseCase
) : ViewModel() {

    constructor(repository: GameLibraryRepository) : this(
        GetConsolesUseCase(repository),
        GetCatalogGamesUseCase(repository),
        GetWishlistUseCase(repository),
        GetOwnedCopiesUseCase(repository),
        AddToWishlistUseCase(repository),
        AddOwnedCopyUseCase(repository)
    )

    private val mutableState = MutableStateFlow(AddGameState())
    val state = mutableState.asStateFlow()

    private val mutableEffects = MutableSharedFlow<AddGameEffect>()
    val effects = mutableEffects.asSharedFlow()

    fun onEvent(event: AddGameEvent) {
        when (event) {
            is AddGameEvent.OnLoad -> loadInternal(event.target)
            is AddGameEvent.OnSearchQueryChange -> updateSearchQuery(event.query)
            is AddGameEvent.OnConsoleFilterChange -> updateConsoleFilter(event.consoleId)
            is AddGameEvent.OnAddToWishlist -> addToWishlistInternal(event.gameId)
            is AddGameEvent.OnStartAddOwned -> startAddOwnedInternal(event.game, event.console)
            is AddGameEvent.OnConditionSelected -> updateCondition(event.condition)
            is AddGameEvent.OnEditionNameChanged -> updateEdition(event.edition)
            AddGameEvent.OnDismissOwnedDialog -> mutableState.update { it.copy(pendingCopyDialog = null) }
            AddGameEvent.OnConfirmAddOwned -> confirmAddOwnedInternal()
        }
    }

    fun load(target: AddGameTarget) = onEvent(AddGameEvent.OnLoad(target))
    fun onSearchQueryChange(query: String) = onEvent(AddGameEvent.OnSearchQueryChange(query))
    fun onConsoleFilterChange(consoleId: Long?) = onEvent(AddGameEvent.OnConsoleFilterChange(consoleId))
    fun onAddToWishlist(gameId: Long) = onEvent(AddGameEvent.OnAddToWishlist(gameId))
    fun onStartAddOwned(game: CatalogGame, console: ConsoleRef) = onEvent(AddGameEvent.OnStartAddOwned(game, console))
    fun onConditionSelected(condition: GameCondition) = onEvent(AddGameEvent.OnConditionSelected(condition))
    fun onEditionNameChanged(edition: String) = onEvent(AddGameEvent.OnEditionNameChanged(edition))
    fun onDismissOwnedDialog() = onEvent(AddGameEvent.OnDismissOwnedDialog)
    fun onConfirmAddOwned() = onEvent(AddGameEvent.OnConfirmAddOwned)

    private fun loadInternal(target: AddGameTarget) {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(target = target, busy = true, error = null) }
        viewModelScope.launch {
            try {
                val (consoles, games, wishlist, owned) = coroutineScope {
                    val c = async { getConsolesUseCase() }
                    val g = async { getCatalogGamesUseCase() }
                    val w = async { getWishlistUseCase() }
                    val o = async { getOwnedCopiesUseCase() }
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

    private fun updateSearchQuery(query: String) {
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

    private fun updateConsoleFilter(consoleId: Long?) {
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

    private fun addToWishlistInternal(gameId: Long) {
        val current = mutableState.value
        if (current.submitting || gameId in current.wishlistedGameIds) return
        mutableState.update { it.copy(submitting = true) }
        viewModelScope.launch {
            try {
                addToWishlistUseCase(gameId)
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

    private fun startAddOwnedInternal(game: CatalogGame, console: ConsoleRef) {
        if (mutableState.value.submitting) return
        mutableState.update {
            it.copy(pendingCopyDialog = PendingCopyDialog(game = game, console = console))
        }
    }

    private fun updateCondition(condition: GameCondition) {
        mutableState.update { current ->
            current.copy(pendingCopyDialog = current.pendingCopyDialog?.copy(condition = condition))
        }
    }

    private fun updateEdition(edition: String) {
        if (edition.length <= 100) {
            mutableState.update { current ->
                current.copy(pendingCopyDialog = current.pendingCopyDialog?.copy(editionName = edition))
            }
        }
    }

    private fun confirmAddOwnedInternal() {
        val current = mutableState.value
        val dialog = current.pendingCopyDialog ?: return
        if (current.submitting) return
        mutableState.update { it.copy(submitting = true) }
        viewModelScope.launch {
            try {
                addOwnedCopyUseCase(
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

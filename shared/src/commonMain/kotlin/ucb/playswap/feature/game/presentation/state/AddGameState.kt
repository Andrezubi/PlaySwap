package ucb.playswap.feature.game.presentation.state

import ucb.playswap.core.network.Failure
import ucb.playswap.feature.game.domain.model.AddGameTarget
import ucb.playswap.feature.game.domain.model.CatalogGame
import ucb.playswap.feature.game.domain.model.ConsoleGamesSection
import ucb.playswap.feature.game.domain.model.ConsoleItem
import ucb.playswap.feature.game.domain.model.ConsoleRef
import ucb.playswap.feature.game.domain.model.GameCondition

data class PendingCopyDialog(
    val game: CatalogGame,
    val console: ConsoleRef,
    val condition: GameCondition = GameCondition.Good,
    val editionName: String = ""
)

data class AddGameState(
    val target: AddGameTarget = AddGameTarget.OWNED,
    val busy: Boolean = false,
    val submitting: Boolean = false,
    val error: Failure? = null,
    val searchQuery: String = "",
    val selectedConsoleId: Long? = null,
    val consoles: List<ConsoleItem> = emptyList(),
    val allGames: List<CatalogGame> = emptyList(),
    val sections: List<ConsoleGamesSection> = emptyList(),
    val wishlistedGameIds: Set<Long> = emptySet(),
    val ownedGameConsolePairs: Set<Pair<Long, Long>> = emptySet(),
    val pendingCopyDialog: PendingCopyDialog? = null
)

sealed interface AddGameEvent {
    data class OnLoad(val target: AddGameTarget) : AddGameEvent
    data class OnSearchQueryChange(val query: String) : AddGameEvent
    data class OnConsoleFilterChange(val consoleId: Long?) : AddGameEvent
    data class OnAddToWishlist(val gameId: Long) : AddGameEvent
    data class OnStartAddOwned(val game: CatalogGame, val console: ConsoleRef) : AddGameEvent
    data class OnConditionSelected(val condition: GameCondition) : AddGameEvent
    data class OnEditionNameChanged(val edition: String) : AddGameEvent
    data object OnDismissOwnedDialog : AddGameEvent
    data object OnConfirmAddOwned : AddGameEvent
}

sealed interface AddGameEffect {
    data object AddedAndBack : AddGameEffect
    data class ShowError(val failure: Failure) : AddGameEffect
}

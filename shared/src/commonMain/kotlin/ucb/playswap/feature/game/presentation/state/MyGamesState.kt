package ucb.playswap.feature.game.presentation.state

import ucb.playswap.core.network.Failure
import ucb.playswap.feature.game.domain.model.OwnedGameCopy
import ucb.playswap.feature.game.domain.model.WishlistItem

data class MyGamesState(
    val busy: Boolean = false,
    val selectedTab: Int = 0,
    val ownedCopies: List<OwnedGameCopy> = emptyList(),
    val wishlist: List<WishlistItem> = emptyList(),
    val error: Failure? = null,
    val removingCopyId: Long? = null,
    val removingWishlistGameId: Long? = null
)

sealed interface MyGamesEvent {
    data object OnLoad : MyGamesEvent
    data object OnRetry : MyGamesEvent
    data class OnSelectTab(val tab: Int) : MyGamesEvent
    data class OnRemoveCopy(val copyId: Long) : MyGamesEvent
    data class OnRemoveFromWishlist(val gameId: Long) : MyGamesEvent
    data object OnAddNewGame : MyGamesEvent
}

sealed interface MyGamesEffect {
    data class ShowError(val failure: Failure) : MyGamesEffect
    data class NavigateToAddGame(val target: String) : MyGamesEffect
}

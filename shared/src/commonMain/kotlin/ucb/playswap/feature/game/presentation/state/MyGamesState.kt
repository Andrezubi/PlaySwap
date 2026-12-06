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

sealed interface MyGamesEffect {
    data class ShowError(val failure: Failure) : MyGamesEffect
}

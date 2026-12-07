package ucb.playswap.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface NavRoute {
    @Serializable data object Splash : NavRoute
    @Serializable data object Welcome : NavRoute
    @Serializable data object Login : NavRoute
    @Serializable data object ConsoleSelection : NavRoute
    @Serializable data class ProfileCreation(val consoleIds: String = "") : NavRoute
    @Serializable data object HomeFeed : NavRoute
    @Serializable data object Notifications : NavRoute
    @Serializable data object Search : NavRoute
    @Serializable data class MatchDetail(val gameId: String) : NavRoute
    @Serializable data object MyGames : NavRoute
    @Serializable data class AddGame(val target: String) : NavRoute
    @Serializable data class RequestForm(
        val gameId: String,
        val offeredId: Long? = null,
        val requestedId: Long? = null
    ) : NavRoute
    @Serializable data object RequestSent : NavRoute
    @Serializable data object ExchangesList : NavRoute
    @Serializable data class RelatedExchanges(val counterpartId: Long) : NavRoute
    @Serializable data object Conversations : NavRoute
    @Serializable data class Chat(val conversationId: Long = 0, val peerId: Long = 0, val exchangeId: Long = 0) : NavRoute
    @Serializable data object Profile : NavRoute
    @Serializable data object Rating : NavRoute
    @Serializable data object Settings : NavRoute
}

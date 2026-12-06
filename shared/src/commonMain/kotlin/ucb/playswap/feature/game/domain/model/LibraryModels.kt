package ucb.playswap.feature.game.domain.model

enum class GameCondition(val apiValue: String) {
    Excellent("Excellent"),
    Good("Good"),
    Fair("Fair"),
    Poor("Poor");

    companion object {
        fun fromApi(value: String): GameCondition =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: Good
    }
}

enum class AddGameTarget {
    OWNED,
    WISHLIST;

    companion object {
        fun fromRoute(value: String): AddGameTarget =
            if (value.equals("wishlist", ignoreCase = true)) WISHLIST else OWNED
    }
}

data class ConsoleItem(
    val id: Long,
    val name: String,
    val manufacturer: String,
    val picture: String?
)

data class ConsoleRef(
    val id: Long,
    val name: String
)

data class CatalogGame(
    val id: Long,
    val name: String,
    val picture: String?,
    val publisher: String?,
    val consoles: List<ConsoleRef>
)

data class OwnedGameCopy(
    val id: Long,
    val gameId: Long,
    val consoleId: Long,
    val title: String,
    val console: String,
    val condition: GameCondition,
    val listingStatus: String,
    val editionName: String?,
    val picture: String?
) {
    val isReserved: Boolean get() = listingStatus.equals("Reserved", ignoreCase = true)
}

data class WishlistItem(
    val id: Long,
    val gameId: Long,
    val title: String,
    val picture: String?,
    val consoles: List<String>,
    val createdAt: String
)

data class ConsoleGamesSection(
    val console: ConsoleItem,
    val games: List<CatalogGame>
)

object CatalogOrganizer {
    fun organizeByConsole(
        consoles: List<ConsoleItem>,
        games: List<CatalogGame>,
        query: String,
        selectedConsoleId: Long?
    ): List<ConsoleGamesSection> {
        val term = query.trim()
        val filteredGames = if (term.isEmpty()) {
            games
        } else {
            games.filter { it.name.contains(term, ignoreCase = true) }
        }
        val targetConsoles = if (selectedConsoleId == null) {
            consoles
        } else {
            consoles.filter { it.id == selectedConsoleId }
        }
        return targetConsoles.mapNotNull { console ->
            val consoleGames = filteredGames
                .filter { game -> game.consoles.any { it.id == console.id } }
                .sortedBy { it.name.lowercase() }
            if (consoleGames.isEmpty()) null else ConsoleGamesSection(console, consoleGames)
        }
    }
}

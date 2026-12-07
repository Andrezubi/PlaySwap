package ucb.playswap

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ucb.playswap.core.network.ApiEndpoint
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.core.network.Session
import ucb.playswap.core.network.SessionStorage
import ucb.playswap.core.network.createHttpClient
import ucb.playswap.feature.game.data.repository.LocalGameImageRepository
import ucb.playswap.feature.game.data.repository.RestGameLibrary
import ucb.playswap.feature.game.domain.model.AddGameTarget
import ucb.playswap.feature.game.domain.model.CatalogGame
import ucb.playswap.feature.game.domain.model.CatalogOrganizer
import ucb.playswap.feature.game.domain.model.ConsoleItem
import ucb.playswap.feature.game.domain.model.ConsoleRef
import ucb.playswap.feature.game.domain.model.GameCondition
import ucb.playswap.feature.game.domain.model.OwnedGameCopy
import ucb.playswap.feature.game.domain.model.WishlistItem
import ucb.playswap.feature.game.domain.repository.GameLibraryRepository
import ucb.playswap.feature.game.presentation.state.AddGameEffect
import ucb.playswap.feature.game.presentation.state.MyGamesEffect
import ucb.playswap.feature.game.presentation.viewmodel.AddGameViewModel
import ucb.playswap.feature.game.presentation.viewmodel.MyGamesViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class GameLibraryTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun cleanup() {
        Dispatchers.resetMain()
    }

    private class FakeLibraryRepository : GameLibraryRepository {
        val ps5 = ConsoleItem(1, "PlayStation 5", "Sony", null)
        val switch = ConsoleItem(2, "Nintendo Switch", "Nintendo", null)
        val gow = CatalogGame(1, "God of War Ragnarok", "god_of_war", "Sony", listOf(ConsoleRef(1, "PlayStation 5")))
        val zelda = CatalogGame(2, "Zelda: Tears of the Kingdom", "zelda_totk", "Nintendo", listOf(ConsoleRef(2, "Nintendo Switch")))
        val elden = CatalogGame(3, "Elden Ring", "elden_ring", "Bandai Namco", listOf(ConsoleRef(1, "PlayStation 5")))

        val copies = mutableListOf(
            OwnedGameCopy(10, 1, 1, "God of War Ragnarok", "PlayStation 5", GameCondition.Good, "Available", null, "god_of_war")
        )
        val wishes = mutableListOf(
            WishlistItem(20, 2, "Zelda: Tears of the Kingdom", "zelda_totk", listOf("Nintendo Switch"), "2026-12-06T00:00:00Z")
        )
        var failRemoveCopyWithConflict = false

        override suspend fun consoles() = listOf(ps5, switch)
        override suspend fun games(query: String, consoleId: Long?) = listOf(gow, zelda, elden)
        override suspend fun ownedCopies() = copies.toList()
        override suspend fun addOwnedCopy(gameId: Long, consoleId: Long, condition: GameCondition, editionName: String?): OwnedGameCopy {
            val game = listOf(gow, zelda, elden).first { it.id == gameId }
            val console = listOf(ps5, switch).first { it.id == consoleId }
            val created = OwnedGameCopy(99, gameId, consoleId, game.name, console.name, condition, "Available", editionName, game.picture)
            copies += created
            return created
        }
        override suspend fun removeOwnedCopy(copyId: Long) {
            if (failRemoveCopyWithConflict) throw ApiFailure(Failure.Conflict)
            copies.removeAll { it.id == copyId }
        }
        override suspend fun wishlist() = wishes.toList()
        override suspend fun addToWishlist(gameId: Long): WishlistItem {
            val game = listOf(gow, zelda, elden).first { it.id == gameId }
            val item = WishlistItem(100, gameId, game.name, game.picture, game.consoles.map { it.name }, "2026-12-06T00:00:00Z")
            wishes += item
            return item
        }
        override suspend fun removeFromWishlist(gameId: Long) {
            wishes.removeAll { it.gameId == gameId }
        }
    }

    @Test
    fun catalogOrganizerGroupsByConsoleAndFiltersBySearchAndConsole() {
        val repo = FakeLibraryRepository()
        val consoles = listOf(repo.ps5, repo.switch)
        val games = listOf(repo.gow, repo.zelda, repo.elden)

        val all = CatalogOrganizer.organizeByConsole(consoles, games, query = "", selectedConsoleId = null)
        assertEquals(2, all.size)
        assertEquals("PlayStation 5", all[0].console.name)
        assertEquals(listOf("Elden Ring", "God of War Ragnarok"), all[0].games.map { it.name })
        assertEquals("Nintendo Switch", all[1].console.name)
        assertEquals(listOf("Zelda: Tears of the Kingdom"), all[1].games.map { it.name })

        val searched = CatalogOrganizer.organizeByConsole(consoles, games, query = "zelda", selectedConsoleId = null)
        assertEquals(1, searched.size)
        assertEquals("Nintendo Switch", searched[0].console.name)

        val consoleFiltered = CatalogOrganizer.organizeByConsole(consoles, games, query = "", selectedConsoleId = 1L)
        assertEquals(1, consoleFiltered.size)
        assertEquals("PlayStation 5", consoleFiltered[0].console.name)
    }

    @Test
    fun myGamesViewModelLoadsAndRemovesOwnedAndWishlist() = runTest(dispatcher) {
        val repo = FakeLibraryRepository()
        val vm = MyGamesViewModel(repo)

        vm.load()
        runCurrent()

        assertFalse(vm.state.value.busy)
        assertEquals(1, vm.state.value.ownedCopies.size)
        assertEquals(1, vm.state.value.wishlist.size)

        vm.selectTab(1)
        assertEquals(1, vm.state.value.selectedTab)

        vm.removeFromWishlist(2L)
        runCurrent()
        assertTrue(vm.state.value.wishlist.isEmpty())

        repo.failRemoveCopyWithConflict = true
        val effect = async(start = CoroutineStart.UNDISPATCHED) { vm.effects.first() }
        vm.removeCopy(10L)
        runCurrent()
        assertEquals(MyGamesEffect.ShowError(Failure.Conflict), effect.await())
        assertEquals(1, vm.state.value.ownedCopies.size)
    }

    @Test
    fun addGameViewModelAddsWishlistAndOwnedWithCondition() = runTest(dispatcher) {
        val repo = FakeLibraryRepository()
        val vm = AddGameViewModel(repo)

        vm.load(AddGameTarget.WISHLIST)
        runCurrent()
        assertEquals(2, vm.state.value.sections.size)

        val wishEffect = async(start = CoroutineStart.UNDISPATCHED) { vm.effects.first() }
        vm.onAddToWishlist(3L)
        runCurrent()
        assertEquals(AddGameEffect.AddedAndBack, wishEffect.await())
        assertTrue(3L in vm.state.value.wishlistedGameIds)

        val vmOwned = AddGameViewModel(repo)
        vmOwned.load(AddGameTarget.OWNED)
        runCurrent()
        vmOwned.onStartAddOwned(repo.elden, ConsoleRef(1, "PlayStation 5"))
        vmOwned.onConditionSelected(GameCondition.Excellent)
        vmOwned.onEditionNameChanged("Launch Edition")
        val ownedEffect = async(start = CoroutineStart.UNDISPATCHED) { vmOwned.effects.first() }
        vmOwned.onConfirmAddOwned()
        runCurrent()
        assertEquals(AddGameEffect.AddedAndBack, ownedEffect.await())
        assertTrue((3L to 1L) in vmOwned.state.value.ownedGameConsolePairs)
        assertEquals("Launch Edition", repo.copies.last().editionName)
        assertEquals(GameCondition.Excellent, repo.copies.last().condition)
    }

    @Test
    fun restGameLibraryCallsExpectedEndpoints() = runTest {
        val headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
        val session = Session(object : SessionStorage {
            override suspend fun read() = "jwt"
            override suspend fun write(token: String?) {}
        }).apply { restore() }

        val handler = MockEngine { req ->
            when {
                req.url.encodedPath == "/consoles" && req.method == HttpMethod.Get ->
                    respond("""[{"id":1,"name":"PlayStation 5","manufacturer":"Sony","picture":null}]""", HttpStatusCode.OK, headers)
                req.url.encodedPath == "/games" && req.method == HttpMethod.Get ->
                    respond("""{"items":[{"id":1,"name":"God of War Ragnarok","picture":"god_of_war","publisher":"Sony","consoles":[{"id":1,"name":"PlayStation 5"}]}],"page":1,"pageSize":50,"totalCount":1}""", HttpStatusCode.OK, headers)
                req.url.encodedPath == "/library/copies" && req.method == HttpMethod.Get ->
                    respond("""{"items":[{"id":10,"gameId":1,"consoleId":1,"title":"God of War Ragnarok","console":"PlayStation 5","condition":"Good","listingStatus":"Available","editionName":null,"picture":"god_of_war"}],"page":1,"pageSize":50,"totalCount":1}""", HttpStatusCode.OK, headers)
                req.url.encodedPath == "/wishlist" && req.method == HttpMethod.Get ->
                    respond("""{"items":[{"id":20,"gameId":2,"title":"Elden Ring","picture":"elden_ring","consoles":["PlayStation 5"],"createdAt":"2026-12-06T00:00:00Z"}],"page":1,"pageSize":50,"totalCount":1}""", HttpStatusCode.OK, headers)
                else -> error("Unexpected ${req.method} ${req.url.encodedPath}")
            }
        }

        createHttpClient(ApiEndpoint("https://unit.test/"), session, handler).use { client ->
            val library = RestGameLibrary(client)
            assertEquals("PlayStation 5", library.consoles().single().name)
            assertEquals("god_of_war", library.games().single().picture)
            assertEquals("God of War Ragnarok", library.ownedCopies().single().title)
            assertEquals("Elden Ring", library.wishlist().single().title)
        }
    }

    @Test
    fun localGameImageRepositoryResolvesGameCoversAndCachesBytes() = runTest {
        var reads = 0
        val expectedBytes = byteArrayOf(1, 2, 3, 4)
        val repo = LocalGameImageRepository { path ->
            reads++
            if (path == "files/GameCovers/god_of_war.png") expectedBytes
            else error("Not found: $path")
        }

        val first = repo.resolveImageBytes("god_of_war")
        val second = repo.resolveImageBytes("god_of_war")
        assertContentEquals(expectedBytes, first)
        assertContentEquals(expectedBytes, second)
        assertEquals(3, reads) // tried .jpg, .jpeg, .png once and cached

        assertNull(repo.resolveImageBytes("missing_game"))

        // Title-slug fallback & accent stripping when Picture is null or underscore-formatted
        val slugRepo = LocalGameImageRepository { path ->
            when (path) {
                "files/GameCovers/pokemon-legends-arceus.jpg",
                "files/GameCovers/zelda-breath-of-the-wild.jpg",
                "files/GameCovers/gran-turismo-7.webp" -> expectedBytes
                else -> error("Not found: $path")
            }
        }
        assertContentEquals(expectedBytes, slugRepo.resolveImageBytes(null, "Pokémon Legends: Arceus"))
        assertContentEquals(expectedBytes, slugRepo.resolveImageBytes(null, "The Legend of Zelda: Breath of the Wild"))
        assertContentEquals(expectedBytes, slugRepo.resolveImageBytes("gran_turismo_7", "Gran Turismo 7"))
    }
}

package ucb.playswap

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import kotlin.test.*
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.feature.auth.domain.model.GeoLocation
import ucb.playswap.feature.auth.domain.model.RegisterData
import ucb.playswap.feature.auth.domain.model.RegistrationConsole
import ucb.playswap.feature.auth.domain.repository.AuthRepository
import ucb.playswap.feature.auth.presentation.viewmodel.AuthEvent
import ucb.playswap.feature.auth.presentation.viewmodel.AuthViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class RegistrationViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun cleanup() {
        Dispatchers.resetMain()
    }

    private class Repository : AuthRepository {

        val registrations =
            mutableListOf<RegisterData>()

        var registrationFailure: Failure? = null

        var consoleFailure: Failure? = null

        var loginCalls = 0

        var catalog = listOf(
            RegistrationConsole(
                1L,
                "PlayStation 5",
                "Sony"
            ),
            RegistrationConsole(
                5L,
                "Nintendo Switch",
                "Nintendo"
            )
        )

        override suspend fun login(
            email: String,
            pass: String
        ) {
            loginCalls++
        }

        override suspend fun register(
            data: RegisterData
        ): Long {

            registrations += data

            registrationFailure?.let {
                throw ApiFailure(it)
            }

            return 42L
        }

        override suspend fun getRegistrationConsoles():
                List<RegistrationConsole> {

            consoleFailure?.let {
                throw ApiFailure(it)
            }

            return catalog
        }
    }

    private fun validRegistration() = RegisterData(
        username = "marcelo_test",
        name = "Marcelo",
        lastname = "Tester",
        email = "marcelo@example.test",
        password = "PlaySwapTest1234",
        biography = "I like video games.",
        location = GeoLocation(
            -17.3895,
            -66.1568
        ),
        consoleIds = listOf(1L, 5L)
    )

    // =========================================
    // SUCCESSFUL REGISTRATION
    // =========================================

    @Test
    fun validRegistrationEmitsSuccess() =
        runTest(dispatcher) {

            val repository = Repository()

            val vm = AuthViewModel(repository)

            val result = async(
                start = CoroutineStart.UNDISPATCHED
            ) {
                vm.registrationSuccess.first()
            }

            val data = validRegistration()

            vm.emitEvent(
                AuthEvent.OnRegister(data)
            )

            assertTrue(
                vm.state.value.isLoading
            )

            runCurrent()

            assertEquals(
                data,
                repository.registrations.single()
            )

            assertEquals(
                42L,
                result.await()
            )

            assertTrue(
                vm.state.value.registrationCompleted
            )

            assertFalse(
                vm.state.value.isLoading
            )

            assertNull(
                vm.state.value.error
            )
        }

    // =========================================
    // INVALID USERNAME
    // =========================================

    @Test
    fun invalidUsernameDoesNotCallRepository() =
        runTest(dispatcher) {

            val repository = Repository()

            val vm = AuthViewModel(repository)

            vm.emitEvent(
                AuthEvent.OnRegister(
                    validRegistration().copy(
                        username = "ab"
                    )
                )
            )

            runCurrent()

            assertEquals(
                Failure.Validation,
                vm.state.value.error
            )

            assertTrue(
                repository.registrations.isEmpty()
            )

            assertFalse(
                vm.state.value.registrationCompleted
            )
        }

    // =========================================
    // INVALID EMAIL
    // =========================================

    @Test
    fun invalidEmailDoesNotCallRepository() =
        runTest(dispatcher) {

            val repository = Repository()

            val vm = AuthViewModel(repository)

            vm.emitEvent(
                AuthEvent.OnRegister(
                    validRegistration().copy(
                        email = "invalid-email"
                    )
                )
            )

            runCurrent()

            assertEquals(
                Failure.Validation,
                vm.state.value.error
            )

            assertTrue(
                repository.registrations.isEmpty()
            )
        }

    // =========================================
    // INVALID PASSWORD
    // =========================================

    @Test
    fun shortPasswordDoesNotCallRepository() =
        runTest(dispatcher) {

            val repository = Repository()

            val vm = AuthViewModel(repository)

            vm.emitEvent(
                AuthEvent.OnRegister(
                    validRegistration().copy(
                        password = "1234567"
                    )
                )
            )

            runCurrent()

            assertEquals(
                Failure.Validation,
                vm.state.value.error
            )

            assertTrue(
                repository.registrations.isEmpty()
            )
        }

    // =========================================
    // INVALID COORDINATES
    // =========================================

    @Test
    fun invalidCoordinatesAreRejectedLocally() =
        runTest(dispatcher) {

            val repository = Repository()

            val vm = AuthViewModel(repository)

            val invalidLocations = listOf(
                GeoLocation(91.0, 0.0),
                GeoLocation(-91.0, 0.0),
                GeoLocation(0.0, 181.0),
                GeoLocation(0.0, -181.0),
                GeoLocation(Double.NaN, 0.0),
                GeoLocation(
                    0.0,
                    Double.POSITIVE_INFINITY
                )
            )

            invalidLocations.forEach { location ->

                vm.emitEvent(
                    AuthEvent.OnRegister(
                        validRegistration().copy(
                            location = location
                        )
                    )
                )

                runCurrent()

                assertEquals(
                    Failure.Validation,
                    vm.state.value.error
                )
            }

            assertTrue(
                repository.registrations.isEmpty()
            )

            assertFalse(
                vm.state.value.registrationCompleted
            )
        }

    // =========================================
    // OPTIONAL LOCATION
    // =========================================

    @Test
    fun registrationWithoutLocationIsAllowed() =
        runTest(dispatcher) {

            val repository = Repository()

            val vm = AuthViewModel(repository)

            vm.emitEvent(
                AuthEvent.OnRegister(
                    validRegistration().copy(
                        location = null
                    )
                )
            )

            runCurrent()

            assertNull(
                repository.registrations
                    .single()
                    .location
            )

            assertTrue(
                vm.state.value.registrationCompleted
            )
        }

    // =========================================
    // BIOGRAPHY VALIDATION
    // =========================================

    @Test
    fun oversizedBiographyIsRejected() =
        runTest(dispatcher) {

            val repository = Repository()

            val vm = AuthViewModel(repository)

            vm.emitEvent(
                AuthEvent.OnRegister(
                    validRegistration().copy(
                        biography = "A".repeat(501)
                    )
                )
            )

            runCurrent()

            assertEquals(
                Failure.Validation,
                vm.state.value.error
            )

            assertTrue(
                repository.registrations.isEmpty()
            )
        }

    // =========================================
    // CONSOLE IDENTIFIER VALIDATION
    // =========================================

    @Test
    fun invalidConsoleIdsAreRejected() =
        runTest(dispatcher) {

            val repository = Repository()

            val vm = AuthViewModel(repository)

            vm.emitEvent(
                AuthEvent.OnRegister(
                    validRegistration().copy(
                        consoleIds = listOf(0L)
                    )
                )
            )

            runCurrent()

            assertEquals(
                Failure.Validation,
                vm.state.value.error
            )

            assertTrue(
                repository.registrations.isEmpty()
            )
        }

    // =========================================
    // DUPLICATE SUBMISSION
    // =========================================

    @Test
    fun doubleSubmissionRegistersOnlyOnce() =
        runTest(dispatcher) {

            val repository = Repository()

            val vm = AuthViewModel(repository)

            val event = AuthEvent.OnRegister(
                validRegistration()
            )

            vm.emitEvent(event)

            vm.emitEvent(event)

            runCurrent()

            assertEquals(
                1,
                repository.registrations.size
            )

            assertTrue(
                vm.state.value.registrationCompleted
            )
        }

    // =========================================
    // CONFLICT AND RETRY
    // =========================================

    @Test
    fun conflictKeepsFormAvailableForRetry() =
        runTest(dispatcher) {

            val repository = Repository().apply {
                registrationFailure =
                    Failure.Conflict
            }

            val vm = AuthViewModel(repository)

            val data = validRegistration()

            vm.emitEvent(
                AuthEvent.OnRegister(data)
            )

            runCurrent()

            assertEquals(
                Failure.Conflict,
                vm.state.value.error
            )

            assertFalse(
                vm.state.value.isLoading
            )

            assertFalse(
                vm.state.value.registrationCompleted
            )

            repository.registrationFailure = null

            vm.emitEvent(
                AuthEvent.OnRegister(
                    data.copy(
                        email = "new@example.test"
                    )
                )
            )

            runCurrent()

            assertEquals(
                2,
                repository.registrations.size
            )

            assertTrue(
                vm.state.value.registrationCompleted
            )

            assertNull(
                vm.state.value.error
            )
        }

    // =========================================
    // NETWORK FAILURE
    // =========================================

    @Test
    fun networkFailureDoesNotCompleteRegistration() =
        runTest(dispatcher) {

            val repository = Repository().apply {
                registrationFailure =
                    Failure.Network
            }

            val vm = AuthViewModel(repository)

            vm.emitEvent(
                AuthEvent.OnRegister(
                    validRegistration()
                )
            )

            runCurrent()

            assertEquals(
                Failure.Network,
                vm.state.value.error
            )

            assertFalse(
                vm.state.value.isLoading
            )

            assertFalse(
                vm.state.value.registrationCompleted
            )
        }

    // =========================================
    // LOAD REAL CATALOG
    // =========================================

    @Test
    fun consoleCatalogIsLoaded() =
        runTest(dispatcher) {

            val repository = Repository()

            val vm = AuthViewModel(repository)

            vm.emitEvent(
                AuthEvent.LoadConsoles
            )

            assertTrue(
                vm.state.value.isLoadingConsoles
            )

            runCurrent()

            assertEquals(
                repository.catalog,
                vm.state.value.consoles
            )

            assertTrue(
                vm.state.value.consolesLoaded
            )

            assertFalse(
                vm.state.value.isLoadingConsoles
            )
        }

    // =========================================
    // CONSOLE SELECTION ORDER
    // =========================================

    @Test
    fun consoleSelectionPreservesOrder() =
        runTest(dispatcher) {

            val vm = AuthViewModel(Repository())

            vm.emitEvent(
                AuthEvent.LoadConsoles
            )

            runCurrent()

            vm.emitEvent(
                AuthEvent.ToggleConsole(5L)
            )

            vm.emitEvent(
                AuthEvent.ToggleConsole(1L)
            )

            assertEquals(
                listOf(5L, 1L),
                vm.state.value.selectedConsoleIds
            )

            vm.emitEvent(
                AuthEvent.ToggleConsole(5L)
            )

            assertEquals(
                listOf(1L),
                vm.state.value.selectedConsoleIds
            )
        }

    // =========================================
    // UNKNOWN CONSOLE
    // =========================================

    @Test
    fun unknownConsoleCannotBeSelected() =
        runTest(dispatcher) {

            val vm = AuthViewModel(Repository())

            vm.emitEvent(
                AuthEvent.LoadConsoles
            )

            runCurrent()

            vm.emitEvent(
                AuthEvent.ToggleConsole(999L)
            )

            assertTrue(
                vm.state.value
                    .selectedConsoleIds
                    .isEmpty()
            )
        }

    // =========================================
    // CATALOG FAILURE AND RETRY
    // =========================================

    @Test
    fun failedCatalogCanBeRetried() =
        runTest(dispatcher) {

            val repository = Repository().apply {
                consoleFailure = Failure.Network
            }

            val vm = AuthViewModel(repository)

            vm.emitEvent(
                AuthEvent.LoadConsoles
            )

            runCurrent()

            assertEquals(
                Failure.Network,
                vm.state.value.consoleError
            )

            assertFalse(
                vm.state.value.consolesLoaded
            )

            repository.consoleFailure = null

            vm.emitEvent(
                AuthEvent.LoadConsoles
            )

            runCurrent()

            assertTrue(
                vm.state.value.consolesLoaded
            )

            assertNull(
                vm.state.value.consoleError
            )

            assertEquals(
                2,
                vm.state.value.consoles.size
            )
        }
}
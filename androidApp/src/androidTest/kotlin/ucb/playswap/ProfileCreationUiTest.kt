package ucb.playswap

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.core.theme.PlaySwapTheme
import ucb.playswap.feature.auth.domain.model.GeoLocation
import ucb.playswap.feature.auth.domain.model.RegisterData
import ucb.playswap.feature.auth.domain.model.RegistrationConsole
import ucb.playswap.feature.auth.domain.repository.AuthRepository
import ucb.playswap.feature.auth.presentation.component.LocationPicker
import ucb.playswap.feature.auth.presentation.screen.RegistrationConsoleSelectionScreen
import ucb.playswap.feature.auth.presentation.screen.RegistrationProfileScreen
import ucb.playswap.feature.auth.presentation.viewmodel.AuthViewModel

class ProfileCreationUiTest {

    @get:Rule
    val compose = createComposeRule()

    private class Repository : AuthRepository {

        val registrations =
            mutableListOf<RegisterData>()

        var registrationFailure: Failure? = null

        override suspend fun login(
            email: String,
            pass: String
        ) = Unit

        override suspend fun register(
            data: RegisterData
        ): Long {

            registrations += data

            registrationFailure?.let {

                throw ApiFailure(it)
            }

            return 42L
        }

        override suspend fun getRegistrationConsoles() =
            listOf(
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
    }

    private fun fillField(
        tag: String,
        value: String
    ) {

        compose.onNodeWithTag(tag)
            .performScrollTo()
            .performTextInput(value)
    }

    private fun fillProfile(
        confirmation: String =
            "PlaySwapTest1234"
    ) {

        fillField(
            "register.username",
            "marcelo_ui"
        )

        fillField(
            "register.name",
            "Marcelo"
        )

        fillField(
            "register.lastname",
            "Tester"
        )

        fillField(
            "register.email",
            "marcelo.ui@example.test"
        )

        fillField(
            "register.password",
            "PlaySwapTest1234"
        )

        fillField(
            "register.confirmPassword",
            confirmation
        )

        fillField(
            "register.biography",
            "I like video games."
        )
    }

    private fun showProfile(
        repository: Repository
    ) {

        val vm = AuthViewModel(repository)

        compose.setContent {

            PlaySwapTheme {

                var completed by remember {
                    mutableStateOf(false)
                }

                if (completed) {

                    androidx.compose.material3.Text(
                        "Registration completed",
                        modifier =
                            androidx.compose.ui.Modifier
                    )

                } else {

                    RegistrationProfileScreen(

                        consoleIds =
                            listOf(1L, 5L),

                        viewModel = vm,

                        onProfileCreated = {
                            completed = true
                        }
                    )
                }
            }
        }
    }

    // =========================================
    // SUCCESSFUL REGISTRATION
    // =========================================

    @Test
    fun successfulRegistrationLeavesProfileForm() {

        val repository = Repository()

        showProfile(repository)

        fillProfile()

        compose.onNodeWithTag(
            "register.submit"
        )
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        compose.waitForIdle()

        compose.onNodeWithText(
            "Registration completed"
        ).assertIsDisplayed()

        compose.onNodeWithTag(
            "register.submit"
        ).assertDoesNotExist()

        compose.runOnIdle {

            assertEquals(
                1,
                repository.registrations.size
            )

            val data =
                repository.registrations.single()

            assertEquals(
                "marcelo_ui",
                data.username
            )

            assertEquals(
                listOf(1L, 5L),
                data.consoleIds
            )

            assertNull(data.location)
        }
    }

    // =========================================
    // DUPLICATE ACCOUNT
    // =========================================

    @Test
    fun conflictShowsErrorAndKeepsProfileForm() {

        val repository = Repository().apply {

            registrationFailure =
                Failure.Conflict
        }

        showProfile(repository)

        fillProfile()

        compose.onNodeWithTag(
            "register.submit"
        )
            .performScrollTo()
            .performClick()

        compose.waitForIdle()

        compose.onNodeWithTag(
            "register.error"
        )
            .performScrollTo()
            .assertIsDisplayed()

        compose.onNodeWithTag(
            "register.submit"
        )
            .performScrollTo()
            .assertIsEnabled()

        compose.onNodeWithTag(
            "register.username"
        )
            .performScrollTo()
            .assertTextContains(
                "marcelo_ui"
            )

        compose.onNodeWithText(
            "Registration completed"
        ).assertDoesNotExist()

        compose.runOnIdle {

            assertEquals(
                1,
                repository.registrations.size
            )
        }
    }

    // =========================================
    // PASSWORD MISMATCH
    // =========================================

    @Test
    fun mismatchedPasswordsPreventRegistration() {

        val repository = Repository()

        showProfile(repository)

        fillProfile(
            confirmation =
                "DifferentPassword1234"
        )

        compose.onNodeWithTag(
            "register.submit"
        )
            .performScrollTo()
            .performClick()

        compose.waitForIdle()

        compose.onNodeWithTag(
            "register.confirmPassword"
        )
            .performScrollTo()
            .assertExists()

        compose.onNodeWithTag(
            "register.submit"
        )
            .performScrollTo()
            .assertIsEnabled()

        compose.onNodeWithText(
            "Registration completed"
        ).assertDoesNotExist()

        compose.runOnIdle {

            assertTrue(
                repository.registrations.isEmpty()
            )
        }
    }

    // =========================================
    // CONSOLE SELECTION
    // =========================================

    @Test
    fun selectedConsolesArePassedToProfile() {

        val repository = Repository()

        val vm = AuthViewModel(repository)

        var selected: List<Long>? = null

        compose.setContent {

            PlaySwapTheme {

                RegistrationConsoleSelectionScreen(

                    viewModel = vm,

                    onContinue = {

                        selected = it
                    }
                )
            }
        }

        compose.waitForIdle()

        compose.onNodeWithTag(
            "register.console.5"
        )
            .performScrollTo()
            .performClick()

        compose.onNodeWithTag(
            "register.console.1"
        )
            .performScrollTo()
            .performClick()

        compose.onNodeWithTag(
            "register.consoles.continue"
        )
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        compose.runOnIdle {

            assertEquals(
                listOf(5L, 1L),
                selected
            )
        }
    }

    // =========================================
    // LOCATION REMOVAL
    // =========================================

    @Test
    fun removingLocationClearsCoordinates() {

        val initial = GeoLocation(
            -17.3895,
            -66.1568
        )

        var result: GeoLocation? = initial

        compose.setContent {

            PlaySwapTheme {

                var location by remember {

                    mutableStateOf<GeoLocation?>(
                        initial
                    )
                }

                LocationPicker(

                    location = location,

                    onLocationChanged = {

                        location = it

                        result = it
                    }
                )
            }
        }

        compose.onNodeWithTag(
            "register.location.coordinates"
        ).assertIsDisplayed()

        compose.onNodeWithTag(
            "register.location.clear"
        ).performClick()

        compose.onNodeWithTag(
            "register.location.coordinates"
        ).assertDoesNotExist()

        compose.onNodeWithTag(
            "register.location.clear"
        ).assertDoesNotExist()

        compose.runOnIdle {

            assertNull(result)
        }
    }

    // =========================================
    // LOCATION PICKER AVAILABLE
    // =========================================

    @Test
    fun profileContainsInteractiveLocationControl() {

        val repository = Repository()

        showProfile(repository)

        compose.onNodeWithTag(
            "register.location.open"
        )
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()

        compose.onNodeWithTag(
            "register.location.coordinates"
        ).assertDoesNotExist()

        compose.runOnIdle {

            assertTrue(
                repository.registrations.isEmpty()
            )
        }
    }
}
package ucb.playswap

import android.os.LocaleList
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.GlobalContext
import ucb.playswap.core.theme.AppLanguage
import ucb.playswap.core.theme.PlaySwapTheme
import ucb.playswap.feature.auth.presentation.viewmodel.AuthViewModel
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeViewModel
import ucb.playswap.feature.notification.presentation.NotificationViewModel
import ucb.playswap.feature.profile.data.StoredPreferences
import ucb.playswap.feature.profile.presentation.screen.SettingsScreen
import ucb.playswap.feature.profile.presentation.viewmodel.*

class DeliveryUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun applicationStartsWithTheDemoGraph() {
        val graph = GlobalContext.get()
        compose.runOnUiThread {
            graph.get<AuthViewModel>()
            graph.get<ExchangeViewModel>()
            graph.get<NotificationViewModel>()
            graph.get<ProfileViewModel>()
            graph.get<PreferencesViewModel>()
        }
        compose.setContent { App() }
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasTestTag("welcome.login") or hasTestTag("home.inbox")).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test fun settingsChangesLanguageAndRestoresTheChoice() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = StoredPreferences(context.cacheDir.resolve("language-${System.nanoTime()}.preferences_pb").path)
        val generation = mutableIntStateOf(0)
        val originalLocale = LocaleList.getDefault()
        try {
            compose.setContent {
                val vm = remember(generation.intValue) { PreferencesViewModel(store) }
                val prefs by vm.preferences.collectAsState()
                prefs?.let {
                    AppLanguage(it.language) {
                        PlaySwapTheme {
                            SettingsScreen(it, vm, {}, {}, {}, {}, {}, {}, {})
                        }
                    }
                }
            }
            compose.onNodeWithTag("language.es").performScrollTo().performClick()
            compose.waitUntil(5_000) { compose.onAllNodesWithText("Configuración").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("language.en").performScrollTo().performClick()
            compose.waitUntil(5_000) { compose.onAllNodesWithText("Settings").fetchSemanticsNodes().isNotEmpty() }
            compose.runOnIdle { generation.intValue++ }
            compose.onNodeWithTag("language.en").assertIsSelected()
            compose.onNodeWithText("Settings").assertExists()
        } finally {
            LocaleList.setDefault(originalLocale)
        }
    }
}

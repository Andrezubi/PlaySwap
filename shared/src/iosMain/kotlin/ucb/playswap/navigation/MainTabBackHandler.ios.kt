package ucb.playswap.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.backhandler.BackHandler

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
internal actual fun MainTabBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled, onBack)
}

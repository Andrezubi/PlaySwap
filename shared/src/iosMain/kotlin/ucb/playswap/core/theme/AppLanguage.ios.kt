package ucb.playswap.core.theme

import androidx.compose.runtime.*
import platform.Foundation.NSUserDefaults

@Composable
actual fun AppLanguage(code: String?, content: @Composable () -> Unit) {
    if (code != null) remember(code) {
        NSUserDefaults.standardUserDefaults.setObject(listOf(code), forKey = "AppleLanguages")
    }
    key(code) { content() }
}

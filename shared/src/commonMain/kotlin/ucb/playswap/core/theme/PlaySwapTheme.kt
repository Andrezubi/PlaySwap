package ucb.playswap.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import edu.ucb.ds.theme.PlaySwapDsTheme

@Composable
fun PlaySwapTheme(
    language: String? = null,
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    PlaySwapDsTheme(dark = dark) {
        if (language == null) content() else AppLanguage(language, content)
    }
}

package ucb.playswap.core.theme

import androidx.compose.runtime.Composable

@Composable
expect fun AppLanguage(code: String?, content: @Composable () -> Unit)

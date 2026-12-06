package ucb.playswap.core.theme

import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Composable
actual fun AppLanguage(code: String?, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val language = code ?: configuration.locales[0].toLanguageTag()
    val localized = remember(context, configuration, language) {
        val locales = LocaleList(Locale.forLanguageTag(language))
        LocaleList.setDefault(locales)
        context.createConfigurationContext(Configuration(configuration).apply { setLocales(locales) })
    }
    CompositionLocalProvider(LocalContext provides localized, LocalConfiguration provides localized.resources.configuration) {
        key(language) { content() }
    }
}

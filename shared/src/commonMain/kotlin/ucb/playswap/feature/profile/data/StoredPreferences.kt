package ucb.playswap.feature.profile.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toPath
import ucb.playswap.feature.profile.domain.*

class StoredPreferences(path: String) : PreferencesRepository {
    private val store = PreferenceDataStoreFactory.createWithPath { path.toPath() }
    private val localeKey = stringPreferencesKey("language")
    private val themeKey = stringPreferencesKey("theme")
    private val pushKey = booleanPreferencesKey("notifications")
    override val preferences = store.data.map { values ->
        Preferences(values[localeKey], AppTheme.entries.find { it.name == values[themeKey] } ?: AppTheme.System,
            values[pushKey] ?: true)
    }

    override suspend fun language(code: String) {
        require(code == "es" || code == "en")
        store.edit { it[localeKey] = code }
    }
    override suspend fun theme(value: AppTheme) { store.edit { it[themeKey] = value.name } }
    override suspend fun notifications(enabled: Boolean) { store.edit { it[pushKey] = enabled } }
}

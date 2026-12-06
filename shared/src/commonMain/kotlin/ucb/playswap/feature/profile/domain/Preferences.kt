package ucb.playswap.feature.profile.domain

import kotlinx.coroutines.flow.Flow

enum class AppTheme { System, Light, Dark }
data class Preferences(val language: String? = null, val theme: AppTheme = AppTheme.System, val notifications: Boolean = true)

interface PreferencesRepository {
    val preferences: Flow<Preferences>
    suspend fun language(code: String)
    suspend fun theme(value: AppTheme)
    suspend fun notifications(enabled: Boolean)
}

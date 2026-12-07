package ucb.playswap.feature.profile.domain.usecase

import kotlinx.coroutines.flow.Flow
import ucb.playswap.feature.profile.domain.AppTheme
import ucb.playswap.feature.profile.domain.OwnProfile
import ucb.playswap.feature.profile.domain.Preferences
import ucb.playswap.feature.profile.domain.PreferencesRepository
import ucb.playswap.feature.profile.domain.ProfileRepository

class GetOwnProfileUseCase(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(): OwnProfile = repository.current()
}

class ObservePreferencesUseCase(
    private val repository: PreferencesRepository
) {
    operator fun invoke(): Flow<Preferences> = repository.preferences
}

class UpdateLanguageUseCase(
    private val repository: PreferencesRepository
) {
    suspend operator fun invoke(code: String) = repository.language(code)
}

class UpdateThemeUseCase(
    private val repository: PreferencesRepository
) {
    suspend operator fun invoke(theme: AppTheme) = repository.theme(theme)
}

class UpdateNotificationsPreferenceUseCase(
    private val repository: PreferencesRepository
) {
    suspend operator fun invoke(enabled: Boolean) = repository.notifications(enabled)
}

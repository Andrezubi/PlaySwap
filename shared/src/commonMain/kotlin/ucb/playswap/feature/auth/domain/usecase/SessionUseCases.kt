package ucb.playswap.feature.auth.domain.usecase

import kotlinx.coroutines.flow.StateFlow
import ucb.playswap.core.network.Session

class ObserveSessionTokenUseCase(
    private val session: Session
) {
    operator fun invoke(): StateFlow<String?> = session.token
}

class RestoreSessionUseCase(
    private val session: Session
) {
    suspend operator fun invoke() {
        session.restore()
    }
}

class LogoutUseCase(
    private val session: Session
) {
    suspend operator fun invoke() {
        session.save(null)
    }
}

package ucb.playswap.core.network

import kotlinx.coroutines.sync.withLock

interface SessionStorage {
    suspend fun read(): String?
    suspend fun write(token: String?)
}

class ApiEndpoint(val url: String, val fallbackUrl: String? = null)

class Session(private val storage: SessionStorage) {
    private val lock = kotlinx.coroutines.sync.Mutex()
    private val current = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val token: kotlinx.coroutines.flow.StateFlow<String?> = current

    suspend fun restore() = lock.withLock { current.value = storage.read() }
    suspend fun save(value: String?) = lock.withLock {
        storage.write(value)
        current.value = value
    }
    suspend fun invalidate(expected: String) = lock.withLock {
        if (current.value == expected) {
            storage.write(null)
            current.value = null
        }
    }
}

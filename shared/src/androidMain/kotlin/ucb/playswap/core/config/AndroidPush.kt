package ucb.playswap.core.config

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.koin.core.context.GlobalContext
import ucb.playswap.feature.profile.domain.PreferencesRepository
import ucb.playswap.core.network.Session

object AndroidPush {
    private data class Registration(val account: String, val device: String, val enabled: Boolean)

    const val CHANNEL = "playswap_events"
    private val currentDevice = MutableStateFlow<String?>(null)

    fun start(context: Context, scope: CoroutineScope) {
        if (Build.VERSION.SDK_INT >= 26) {
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                NotificationChannel(CHANNEL, "PlaySwap", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val koin = GlobalContext.get()
        val session = koin.get<Session>()
        val client = koin.get<HttpClient>()
        scope.launch {
            while (currentDevice.value == null) {
                val token = attempt { FirebaseMessaging.getInstance().token.await() }
                if (token != null) currentDevice.compareAndSet(null, token)
                else delay(30_000)
            }
        }
        scope.launch {
            val preferences = koin.get<PreferencesRepository>()
            var applied: Registration? = null
            suspend fun unregister(account: String, device: String) = client.post("devices/push/unregister") {
                bearerAuth(account)
                setBody(mapOf("token" to device))
            }
            val retry = flow {
                while (true) {
                    emit(Unit)
                    delay(30_000)
                }
            }
            combine(session.token, currentDevice, preferences.preferences, retry) { account, device, settings, _ ->
                if (account == null || device == null) null else Registration(account, device, settings.notifications)
            }.collect { target ->
                if (target == applied) return@collect
                val previous = applied
                if (previous?.enabled == true && (previous.device != target?.device || previous.account != target.account)) {
                    val removed = attempt { unregister(previous.account, previous.device) }
                    if (removed == null && (target == null || !target.enabled || previous.device != target.device)) return@collect
                }
                if (target == null) {
                    applied = null
                } else if (session.token.value == target.account) {
                    val result = attempt {
                        if (target.enabled) client.put("devices/push") {
                            bearerAuth(target.account)
                            setBody(mapOf("token" to target.device))
                        } else unregister(target.account, target.device)
                    }
                    if (result != null) applied = target
                }
            }
        }
    }

    internal fun updateToken(token: String) { currentDevice.value = token }

    private suspend fun <T> attempt(action: suspend () -> T): T? = try {
        action()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }
}

class PlaySwapMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) = AndroidPush.updateToken(token)

    override fun onMessageReceived(message: RemoteMessage) {
        val notification = message.notification ?: return
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return
        val openApp = PendingIntent.getActivity(this, 0, launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        getSystemService(NotificationManager::class.java)?.notify(
            message.messageId?.hashCode() ?: System.nanoTime().toInt(),
            NotificationCompat.Builder(this, AndroidPush.CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(notification.title ?: "PlaySwap")
                .setContentText(notification.body)
                .setDefaults(NotificationCompat.DEFAULT_SOUND)
                .setAutoCancel(true)
                .setContentIntent(openApp)
                .build()
        )
    }
}

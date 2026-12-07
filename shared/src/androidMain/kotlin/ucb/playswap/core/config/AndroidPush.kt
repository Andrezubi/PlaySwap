package ucb.playswap.core.config

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.core.context.GlobalContext
import playswap.shared.generated.resources.Res
import playswap.shared.generated.resources.inbox_accepted
import playswap.shared.generated.resources.inbox_new_message
import playswap.shared.generated.resources.inbox_other
import playswap.shared.generated.resources.inbox_proposed
import ucb.playswap.core.network.Session
import ucb.playswap.feature.notification.domain.NotificationFilter
import ucb.playswap.feature.notification.domain.NotificationItem
import ucb.playswap.feature.notification.domain.NotificationRepository
import ucb.playswap.feature.profile.domain.PreferencesRepository
import java.util.concurrent.TimeUnit

object AndroidPush {
    const val CHANNEL = "playswap_events"
    private const val WORK_NAME = "playswap_local_notifications"
    private const val PREFS_NAME = "playswap_local_push"
    private const val KEY_LAST_ID = "last_notified_id"
    private const val POLL_INTERVAL_MS = 15_000L

    private var pollJob: Job? = null

    fun start(context: Context, scope: CoroutineScope) {
        ensureChannel(context)
        val koin = GlobalContext.get()
        val session = koin.get<Session>()
        val preferences = koin.get<PreferencesRepository>()

        scope.launch {
            combine(session.token, preferences.preferences) { token, settings ->
                token != null && settings.notifications
            }.collect { enabled ->
                if (enabled) {
                    scheduleBackgroundSync(context)
                    if (pollJob?.isActive != true) {
                        pollJob = scope.launch {
                            while (isActive) {
                                attempt { checkAndNotify(context) }
                                delay(POLL_INTERVAL_MS)
                            }
                        }
                    }
                } else {
                    pollJob?.cancel()
                    pollJob = null
                    cancelBackgroundSync(context)
                }
            }
        }
    }

    internal suspend fun checkAndNotify(context: Context) {
        val koin = GlobalContext.get()
        val session = koin.get<Session>()
        if (session.token.value == null) return
        val preferences = koin.get<PreferencesRepository>()
        if (!preferences.preferences.first().notifications) return

        val repository = koin.get<NotificationRepository>()
        val page = repository.page(1)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastId = prefs.getLong(KEY_LAST_ID, 0L)
        val toShow = NotificationFilter.unseenUnread(page.items, lastId)
        val newMax = NotificationFilter.maxId(page.items, lastId)
        if (newMax > lastId) {
            prefs.edit().putLong(KEY_LAST_ID, newMax).apply()
        }
        toShow.forEach { item -> showNotification(context, item) }
    }

    private suspend fun showNotification(context: Context, item: NotificationItem) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        ensureChannel(context)
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        val openApp = PendingIntent.getActivity(
            context,
            item.id.toInt(),
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val messageRes = when (item.type) {
            "ExchangeProposed" -> Res.string.inbox_proposed
            "ExchangeAccepted" -> Res.string.inbox_accepted
            "NewMessage" -> Res.string.inbox_new_message
            else -> Res.string.inbox_other
        }
        val body = getString(messageRes)
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        context.getSystemService(NotificationManager::class.java)?.notify(
            item.id.toInt(),
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("PlaySwap")
                .setContentText(body)
                .setSound(soundUri)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(openApp)
                .build()
        )
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL,
                "PlaySwap",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones de PlaySwap"
                setSound(soundUri, audioAttributes)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 250, 250)
                enableLights(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun scheduleBackgroundSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<LocalNotificationWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private fun cancelBackgroundSync(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private suspend fun <T> attempt(action: suspend () -> T): T? = try {
        action()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }
}

class LocalNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val session = GlobalContext.get().get<Session>()
            if (session.token.value == null) {
                session.restore()
            }
            AndroidPush.checkAndNotify(applicationContext)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

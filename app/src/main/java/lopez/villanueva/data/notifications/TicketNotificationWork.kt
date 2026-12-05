package lopez.villanueva.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import lopez.villanueva.MainActivity
import lopez.villanueva.R
import lopez.villanueva.data.api.ApiConfigStore
import lopez.villanueva.data.api.ApiResult
import lopez.villanueva.data.api.ZammadAccessTokenPolicy
import lopez.villanueva.data.api.ZammadApi
import lopez.villanueva.data.session.EncryptedZammadCredentialsStore
import lopez.villanueva.data.session.ZammadAccessTokenName
import lopez.villanueva.data.session.ZammadLoginCredentials
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.concurrent.TimeUnit

class ZammadTicketNotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val context = applicationContext
        val notificationSettings = TicketNotificationSettings(context)
        if (!notificationSettings.isEnabled() || !TicketNotificationCenter.canPost(context)) {
            return Result.success()
        }

        return try {
            val credentialsStore = EncryptedZammadCredentialsStore(context)
            val storedCredentials = withContext(Dispatchers.IO) {
                credentialsStore.load()
            } ?: return Result.success()
            val apiBaseUrl = storedCredentials.apiBaseUrl ?: ApiConfigStore(context).getApiBaseUrl()
            ?: return Result.failure()
            val credentials = if (!storedCredentials.accessToken.isNullOrBlank()) {
                storedCredentials
            } else {
                val legacyPassword = storedCredentials.legacyPassword
                    ?: return handleApiFailure(401)
                val loginCredentials =
                    ZammadLoginCredentials(storedCredentials.username, legacyPassword)
                val tokenName = ZammadAccessTokenName.create()
                val tokenResult = ZammadApi(
                    context = context,
                    baseUrl = apiBaseUrl,
                    authorizationHeaderProvider = loginCredentials::basicAuthorizationHeader,
                ).createAccessTokenAwait(ZammadAccessTokenPolicy.appToken(tokenName))
                when (tokenResult) {
                    is ApiResult.Success -> storedCredentials.withAccessToken(
                        tokenResult.data.token,
                        tokenName,
                        apiBaseUrl
                    ).also { session ->
                        withContext(Dispatchers.IO) { credentialsStore.save(session) }
                    }

                    is ApiResult.Failure -> return handleApiFailure(tokenResult.error.statusCode)
                }
            }
            val result = ZammadApi(
                context = context,
                baseUrl = credentials.apiBaseUrl ?: apiBaseUrl,
                authorizationHeaderProvider = credentials::bearerAuthorizationHeader,
            ).listTicketsAwait(perPage = MAX_TICKETS_PER_SYNC)

            when (result) {
                is ApiResult.Success -> {
                    val snapshotStore = TicketUpdateSnapshotStore(context)
                    val previous = snapshotStore.load()
                    val current = TicketChangeDetector.snapshot(result.data)
                    val changes = TicketChangeDetector.detect(previous, result.data)
                    snapshotStore.save(current)
                    changes.forEach { change ->
                        TicketNotificationCenter.postTicketChange(
                            context,
                            change
                        )
                    }
                    Result.success()
                }

                is ApiResult.Failure -> handleApiFailure(result.error.statusCode)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: IOException) {
            Log.w(TAG, "Unable to read or save background sync state.", error)
            Result.retry()
        } catch (error: GeneralSecurityException) {
            Log.w(TAG, "Unable to access encrypted background credentials.", error)
            Result.retry()
        } catch (error: SerializationException) {
            Log.w(TAG, "Unable to decode background ticket state.", error)
            Result.failure()
        } catch (error: IllegalStateException) {
            Log.w(TAG, "Background ticket sync is not configured.", error)
            Result.failure()
        } catch (error: IllegalArgumentException) {
            Log.w(TAG, "Background ticket sync configuration is invalid.", error)
            Result.failure()
        }
    }

    private suspend fun handleApiFailure(statusCode: Int?): Result {
        if (statusCode == 401 || statusCode == 403) {
            withContext(Dispatchers.IO) {
                EncryptedZammadCredentialsStore(applicationContext).clear()
            }
            TicketNotificationSettings(applicationContext).setEnabled(enabled = false)
            TicketNotificationWork.cancel(applicationContext)
            TicketNotificationCenter.postSessionExpired(applicationContext)
            return Result.success()
        }
        Log.w(TAG, "Background ticket sync failed (HTTP $statusCode).")
        return if (statusCode == null || statusCode >= 500 || statusCode == 429) {
            Result.retry()
        } else {
            Result.success()
        }
    }

    private companion object {
        const val TAG = "ZammadTicketSync"
        const val MAX_TICKETS_PER_SYNC = 100
    }
}

internal class TicketNotificationSettings(context: Context) {
    private val preferences =
        context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun isEnabled(): Boolean = preferences.getBoolean(ENABLED_KEY, false)

    fun setEnabled(enabled: Boolean) {
        preferences.edit { putBoolean(ENABLED_KEY, enabled) }
    }

    private companion object {
        const val PREFERENCES = "ticket_notification_settings"
        const val ENABLED_KEY = "notifications_enabled"
    }
}

internal object TicketNotificationWork {
    private const val UNIQUE_WORK_NAME = "zammad_ticket_change_notifications"

    fun schedule(context: Context) {
        val request =
            PeriodicWorkRequestBuilder<ZammadTicketNotificationWorker>(5, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}

internal object TicketNotificationCenter {
    private const val CHANNEL_ID = "zammad_ticket_updates"
    private const val SESSION_EXPIRED_NOTIFICATION_ID = 0x5A4D

    fun canPost(context: Context): Boolean {
        return !(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) && NotificationManagerCompat.from(context)
            .areNotificationsEnabled()
    }

    fun postTicketChange(context: Context, change: TicketChange) {
        val (ticket, isNew) = change
        val number = ticket.number ?: ticket.id.toString()
        post(
            context = context,
            id = ticket.id.hashCode(),
            title = context.getString(
                if (isNew) R.string.notification_new_ticket_title else R.string.notification_updated_ticket_title,
                number,
            ),
            text = ticket.title,
        )
    }

    fun postSessionExpired(context: Context) {
        post(
            context = context,
            id = SESSION_EXPIRED_NOTIFICATION_ID,
            title = context.getString(R.string.notification_session_expired_title),
            text = context.getString(R.string.notification_session_expired_text),
        )
    }

    private fun post(context: Context, id: Int, title: String, text: String) {
        if (!canPost(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (error: SecurityException) {
            Log.w("ZammadTicketSync", "Notification permission was revoked before posting.", error)
        }
    }
}

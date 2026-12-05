package lopez.villanueva.data.notifications

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import lopez.villanueva.data.api.ApiResult
import lopez.villanueva.data.api.ZammadApi
import lopez.villanueva.data.session.EncryptedZammadCredentialsStore
import lopez.villanueva.data.session.PendingZammadTokenRevocation
import java.io.IOException
import java.security.GeneralSecurityException

internal class ZammadTokenRevocationWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val apiBaseUrl = inputData.getString(KEY_API_BASE_URL) ?: return Result.failure()
        val tokenName = inputData.getString(KEY_TOKEN_NAME) ?: return Result.failure()
        val store = EncryptedZammadCredentialsStore(applicationContext)

        return try {
            val revocation = withContext(Dispatchers.IO) {
                store.pendingTokenRevocations().firstOrNull {
                    it.apiBaseUrl == apiBaseUrl && it.tokenName == tokenName
                }
            } ?: return Result.success()
            val result = ZammadApi(
                context = applicationContext,
                accessTokenProvider = { revocation.accessToken },
                baseUrl = revocation.apiBaseUrl,
            ).revokeAccessTokenNamedAwait(revocation.tokenName)
            when (result) {
                is ApiResult.Success -> {
                    withContext(Dispatchers.IO) { store.completeTokenRevocation(revocation) }
                    Result.success()
                }

                is ApiResult.Failure -> {
                    Log.w(
                        TAG,
                        "Access-token revocation failed with HTTP ${result.error.statusCode}."
                    )
                    if (result.error.statusCode == null || result.error.statusCode >= 500 || result.error.statusCode == 429) {
                        Result.retry()
                    } else {
                        Result.failure()
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: IOException) {
            Log.w(TAG, "Unable to read or update pending token revocations.", error)
            Result.retry()
        } catch (error: GeneralSecurityException) {
            Log.w(TAG, "Unable to access encrypted token revocations.", error)
            Result.retry()
        } catch (error: SerializationException) {
            Log.w(TAG, "Unable to decode pending token revocations.", error)
            Result.retry()
        } catch (error: IllegalArgumentException) {
            Log.e(TAG, "Invalid configuration for pending token revocation.", error)
            Result.failure()
        }
    }

    private companion object {
        const val TAG = "ZammadTokenRevocation"
        const val KEY_API_BASE_URL = "api_base_url"
        const val KEY_TOKEN_NAME = "token_name"
    }
}

internal object ZammadTokenRevocationWork {
    private const val UNIQUE_WORK_PREFIX = "zammad_token_revocation"
    private const val KEY_API_BASE_URL = "api_base_url"
    private const val KEY_TOKEN_NAME = "token_name"

    fun schedule(context: Context, revocation: PendingZammadTokenRevocation) {
        val request = OneTimeWorkRequestBuilder<ZammadTokenRevocationWorker>()
            .setInputData(
                workDataOf(
                    KEY_API_BASE_URL to revocation.apiBaseUrl,
                    KEY_TOKEN_NAME to revocation.tokenName,
                ),
            )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        val uniqueName =
            "$UNIQUE_WORK_PREFIX-${revocation.apiBaseUrl.hashCode()}-${revocation.tokenName}"
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(uniqueName, ExistingWorkPolicy.KEEP, request)
    }
}

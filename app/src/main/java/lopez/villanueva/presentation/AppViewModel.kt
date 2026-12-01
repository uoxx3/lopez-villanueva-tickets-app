package lopez.villanueva.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import lopez.villanueva.R
import lopez.villanueva.components.AppSnackbar
import lopez.villanueva.data.api.ApiResult
import lopez.villanueva.data.api.ZammadApi
import lopez.villanueva.data.api.ZammadTicket
import lopez.villanueva.data.api.ZammadUser
import lopez.villanueva.data.notifications.TicketNotificationSettings
import lopez.villanueva.data.notifications.TicketNotificationWork
import lopez.villanueva.data.session.EncryptedZammadCredentialsStore
import lopez.villanueva.data.session.ZammadCredentials
import java.io.IOException
import java.security.GeneralSecurityException

data class AppUiState(
    val currentUser: ZammadUser? = null,
    val tickets: List<ZammadTicket> = emptyList(),
    val isAuthenticating: Boolean = false,
    val isTicketsLoading: Boolean = false,
    val hasStoredCredentials: Boolean = false,
    val notificationsEnabled: Boolean = false,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val notificationSettings = TicketNotificationSettings(appContext)
    private val mutableUiState = MutableStateFlow(
        AppUiState(notificationsEnabled = notificationSettings.isEnabled()),
    )
    val uiState = mutableUiState.asStateFlow()

    private var activeCredentials: ZammadCredentials? = null
    private var ticketLoadJob: Job? = null
    private val initializationJob = viewModelScope.launch { initializeStoredSettings() }

    fun login(username: String, password: String, rememberForNotifications: Boolean) {
        if (mutableUiState.value.isAuthenticating) return
        mutableUiState.update { it.copy(isAuthenticating = true) }
        viewModelScope.launch {
            var credentialsToLoad: ZammadCredentials? = null
            try {
                initializationJob.join()
                val credentials = ZammadCredentials(username.trim(), password)
                when (val result = ZammadApi(
                    context = appContext,
                    authorizationHeaderProvider = credentials::authorizationHeader,
                ).getCurrentUserAwait()) {
                    is ApiResult.Success -> {
                        withContext(Dispatchers.IO) {
                            if (rememberForNotifications) credentialsStore().save(credentials)
                            else credentialsStore().clear()
                        }
                        if (!rememberForNotifications) notificationSettings.setEnabled(false)
                        mutableUiState.update {
                            it.copy(
                                currentUser = result.data,
                                tickets = emptyList(),
                                isTicketsLoading = true,
                                hasStoredCredentials = rememberForNotifications,
                                notificationsEnabled = rememberForNotifications && notificationSettings.isEnabled(),
                            )
                        }
                        activeCredentials = credentials
                        credentialsToLoad = credentials
                        AppSnackbar.show(appContext, R.string.login_success)
                    }
                    is ApiResult.Failure -> AppSnackbar.show(
                        appContext,
                        R.string.login_failed,
                        result.error.message,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IllegalArgumentException) {
                AppSnackbar.show(appContext, R.string.login_invalid_input)
            } catch (_: IllegalStateException) {
                AppSnackbar.show(appContext, R.string.api_configuration_missing)
            } catch (error: IOException) {
                AppSnackbar.show(appContext, R.string.credentials_storage_error, error.localizedMessage.orEmpty())
            } catch (_: GeneralSecurityException) {
                AppSnackbar.show(appContext, R.string.credentials_storage_security_error)
            } catch (_: SerializationException) {
                AppSnackbar.show(appContext, R.string.credentials_storage_serialization_error)
            } finally {
                mutableUiState.update { it.copy(isAuthenticating = false) }
            }
            credentialsToLoad?.let(::loadTickets)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean): Boolean {
        if (enabled && !mutableUiState.value.hasStoredCredentials) return false
        notificationSettings.setEnabled(enabled)
        mutableUiState.update { it.copy(notificationsEnabled = enabled) }
        if (enabled) TicketNotificationWork.schedule(appContext)
        else TicketNotificationWork.cancel(appContext)
        return true
    }

    fun logout() {
        ticketLoadJob?.cancel()
        TicketNotificationWork.cancel(appContext)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { credentialsStore().clear() }
                notificationSettings.setEnabled(false)
                activeCredentials = null
                mutableUiState.value = AppUiState()
            } catch (error: IOException) {
                AppSnackbar.show(appContext, R.string.credentials_clear_error, error.localizedMessage.orEmpty())
            }
        }
    }

    private fun credentialsStore() = EncryptedZammadCredentialsStore(appContext)

    private suspend fun initializeStoredSettings() {
        try {
            val hasStoredCredentials = withContext(Dispatchers.IO) {
                credentialsStore().load() != null
            }
            val notificationsEnabled = hasStoredCredentials && notificationSettings.isEnabled()
            if (!hasStoredCredentials) notificationSettings.setEnabled(false)
            mutableUiState.update {
                it.copy(
                    hasStoredCredentials = hasStoredCredentials,
                    notificationsEnabled = notificationsEnabled,
                )
            }
            if (notificationsEnabled) TicketNotificationWork.schedule(appContext)
            else TicketNotificationWork.cancel(appContext)
        } catch (error: IOException) {
            AppSnackbar.show(appContext, R.string.saved_session_read_error, error.localizedMessage.orEmpty())
        } catch (_: GeneralSecurityException) {
            AppSnackbar.show(appContext, R.string.saved_session_security_error)
        } catch (_: SerializationException) {
            notificationSettings.setEnabled(false)
            AppSnackbar.show(appContext, R.string.saved_session_corrupt)
        }
    }

    private fun loadTickets(credentials: ZammadCredentials) {
        ticketLoadJob?.cancel()
        ticketLoadJob = viewModelScope.launch {
            mutableUiState.update { it.copy(isTicketsLoading = true) }
            try {
                when (val result = ZammadApi(
                    context = appContext,
                    authorizationHeaderProvider = credentials::authorizationHeader,
                ).listTicketsAwait(perPage = 100)) {
                    is ApiResult.Success -> mutableUiState.update { it.copy(tickets = result.data) }
                    is ApiResult.Failure -> AppSnackbar.show(
                        appContext,
                        R.string.tickets_load_failed,
                        result.error.message,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: IllegalArgumentException) {
                AppSnackbar.show(appContext, R.string.api_configuration_invalid, error.localizedMessage.orEmpty())
            } catch (_: IllegalStateException) {
                AppSnackbar.show(appContext, R.string.api_configuration_missing)
            } finally {
                mutableUiState.update { it.copy(isTicketsLoading = false) }
            }
        }
    }
}

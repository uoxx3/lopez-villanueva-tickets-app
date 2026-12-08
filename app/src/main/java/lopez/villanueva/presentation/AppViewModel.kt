package lopez.villanueva.presentation

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import lopez.villanueva.R
import lopez.villanueva.components.AppSnackbar
import lopez.villanueva.data.api.ApiConfigStore
import lopez.villanueva.data.api.ApiError
import lopez.villanueva.data.api.ApiResult
import lopez.villanueva.data.api.CachedTicketLookups
import lopez.villanueva.data.api.TicketCacheStore
import lopez.villanueva.data.api.ZammadAccessTokenPolicy
import lopez.villanueva.data.api.ZammadApi
import lopez.villanueva.data.api.ZammadArticleCreateRequest
import lopez.villanueva.data.api.ZammadGroup
import lopez.villanueva.data.api.ZammadTicket
import lopez.villanueva.data.api.ZammadTicketArticle
import lopez.villanueva.data.api.ZammadTicketCreateRequest
import lopez.villanueva.data.api.ZammadTicketPriority
import lopez.villanueva.data.api.ZammadTicketState
import lopez.villanueva.data.api.ZammadTicketUpdateRequest
import lopez.villanueva.data.api.ZammadUser
import lopez.villanueva.data.notifications.TicketNotificationSettings
import lopez.villanueva.data.notifications.TicketNotificationWork
import lopez.villanueva.data.notifications.ZammadTokenRevocationWork
import lopez.villanueva.data.serialization.AppJson
import lopez.villanueva.data.session.EncryptedZammadCredentialsStore
import lopez.villanueva.data.session.PendingZammadTokenRevocation
import lopez.villanueva.data.session.ZammadAccessTokenName
import lopez.villanueva.data.session.ZammadCredentials
import lopez.villanueva.data.session.ZammadLoginCredentials
import lopez.villanueva.extensions.toHtmlFromMarkdown
import java.io.IOException
import java.security.GeneralSecurityException

data class AppUiState(
    val isInitializing: Boolean = true,
    val currentUser: ZammadUser? = null,
    val tickets: List<ZammadTicket> = emptyList(),
    val ticketCustomerNames: Map<Long, String> = emptyMap(),
    val groups: List<ZammadGroup> = emptyList(),
    val priorities: List<ZammadTicketPriority> = emptyList(),
    val states: List<ZammadTicketState> = emptyList(),
    val selectedTicket: ZammadTicket? = null,
    val ticketArticles: List<ZammadTicketArticle> = emptyList(),
    val isTicketDetailLoading: Boolean = false,
    val isUpdatingTicket: Boolean = false,
    val isSendingTicketReply: Boolean = false,
    val isAuthenticating: Boolean = false,
    val isTicketsLoading: Boolean = false,
    val isTicketsRefreshing: Boolean = false,
    val isCreateOptionsLoading: Boolean = false,
    val isCreateOptionsRefreshing: Boolean = false,
    val isCreatingTicket: Boolean = false,
    val hasStoredCredentials: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val dashboardStateIds: Set<Long>? = null,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val notificationSettings = TicketNotificationSettings(appContext)
    private val dashboardPreferences = appContext.getSharedPreferences(
        "dashboard_preferences",
        Context.MODE_PRIVATE,
    )
    private val mutableUiState = MutableStateFlow(
        AppUiState(
            notificationsEnabled = notificationSettings.isEnabled(),
        ),
    )
    val uiState = mutableUiState.asStateFlow()

    private var activeCredentials: ZammadCredentials? = null
    private var ticketLoadJob: Job? = null
    private var ticketCustomerNamesJob: Job? = null
    private var ticketDetailJob: Job? = null
    private var ticketStateUpdateJob: Job? = null
    private var ticketReplyJob: Job? = null
    private var createOptionsJob: Job? = null
    private val initializationJob = viewModelScope.launch { initializeStoredSettings() }

    fun login(username: String, password: String, rememberForNotifications: Boolean) {
        if (mutableUiState.value.isAuthenticating) return
        mutableUiState.update { it.copy(isAuthenticating = true) }
        viewModelScope.launch {
            var credentialsToLoad: ZammadCredentials? = null
            try {
                initializationJob.join()
                val loginCredentials = ZammadLoginCredentials(username.trim(), password)
                when (val result = authenticate(loginCredentials)) {
                    is ApiResult.Success -> {
                        val (credentials, user) = result.data
                        ticketCustomerNamesJob?.cancel()
                        withContext(Dispatchers.IO) {
                            if (rememberForNotifications) credentialsStore().save(credentials)
                            else credentialsStore().clear()
                        }
                        cacheUser(credentials.username, user)
                        if (!rememberForNotifications) notificationSettings.setEnabled(false)
                        mutableUiState.update {
                            it.copy(
                                currentUser = user,
                                tickets = emptyList(),
                                ticketCustomerNames = emptyMap(),
                                groups = emptyList(),
                                priorities = emptyList(),
                                states = emptyList(),
                                isTicketsLoading = true,
                                hasStoredCredentials = rememberForNotifications,
                                notificationsEnabled = rememberForNotifications && notificationSettings.isEnabled(),
                                dashboardStateIds = readDashboardStateIds(credentials.apiBaseUrl),
                            )
                        }
                        activeCredentials = credentials
                        credentialsToLoad = credentials
                        AppSnackbar.show(appContext, R.string.login_success)
                    }

                    is ApiResult.Failure -> {
                        val errorJson = AppJson.parseOrNull(result.error.message) as? JsonObject
                        val errorMessage = sequenceOf("error_human", "error")
                            .firstNotNullOfOrNull { key ->
                                (errorJson?.get(key) as? JsonPrimitive)
                                    ?.takeIf(JsonPrimitive::isString)
                                    ?.content
                            } ?: result.error.message

                        AppSnackbar.show(
                            appContext,
                            R.string.login_failed,
                            errorMessage,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IllegalArgumentException) {
                AppSnackbar.show(appContext, R.string.login_invalid_input)
            } catch (_: IllegalStateException) {
                AppSnackbar.show(appContext, R.string.api_configuration_missing)
            } catch (error: IOException) {
                AppSnackbar.show(
                    appContext,
                    R.string.credentials_storage_error,
                    error.localizedMessage.orEmpty()
                )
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

    private suspend fun loadTicketCustomerNames(
        credentials: ZammadCredentials,
        api: ZammadApi,
        tickets: List<ZammadTicket>,
    ) {
        val requesterId = mutableUiState.value.currentUser?.id ?: return
        val apiBaseUrl = credentials.apiBaseUrl ?: return
        val knownNames = mutableUiState.value.ticketCustomerNames
        val unresolvedCustomerIds = tickets.mapNotNull(ZammadTicket::customerId)
            .distinct()
            .filterNot { it == requesterId }
            .filterNot(knownNames::containsKey)

        if (unresolvedCustomerIds.isEmpty()) return

        val ticketCache = TicketCacheStore(appContext)
        val cachedNames = try {
            withContext(Dispatchers.IO) {
                unresolvedCustomerIds.mapNotNull { customerId ->
                    ticketCache.loadTicketCustomerName(apiBaseUrl, requesterId, customerId)
                        ?.let { customerId to it }
                }.toMap()
            }
        } catch (error: IOException) {
            AppSnackbar.show(
                appContext,
                R.string.tickets_cache_read_failed,
                error.localizedMessage.orEmpty(),
            )
            emptyMap()
        } catch (_: GeneralSecurityException) {
            AppSnackbar.show(appContext, R.string.tickets_cache_security_failed)
            emptyMap()
        } catch (_: SerializationException) {
            AppSnackbar.show(appContext, R.string.tickets_cache_corrupt)
            emptyMap()
        }
        if (cachedNames.isNotEmpty()) {
            mutableUiState.update {
                it.copy(ticketCustomerNames = it.ticketCustomerNames + cachedNames)
            }
        }

        val customerIdsToFetch = unresolvedCustomerIds.filterNot(cachedNames::containsKey)
        if (customerIdsToFetch.isEmpty()) return
        val requestLimit = Semaphore(permits = 4)
        val results = coroutineScope {
            customerIdsToFetch.map { customerId ->
                async {
                    customerId to requestLimit.withPermit { api.getUserAwait(customerId) }
                }
            }.awaitAll()
        }
        val resolvedNames = mutableMapOf<Long, String>()
        var firstFailure: String? = null
        results.forEach { (customerId, result) ->
            when (result) {
                is ApiResult.Success -> {
                    result.data.displayNameOrNull()?.let { resolvedNames[customerId] = it }
                }

                is ApiResult.Failure -> if (firstFailure == null) {
                    firstFailure = result.error.message
                }
            }
        }
        if (resolvedNames.isNotEmpty()) {
            mutableUiState.update {
                it.copy(ticketCustomerNames = it.ticketCustomerNames + resolvedNames)
            }
            try {
                withContext(Dispatchers.IO) {
                    resolvedNames.forEach { (customerId, name) ->
                        ticketCache.saveTicketCustomerName(
                            apiBaseUrl,
                            requesterId,
                            customerId,
                            name
                        )
                    }
                }
            } catch (error: IOException) {
                AppSnackbar.show(
                    appContext,
                    R.string.tickets_cache_write_failed,
                    error.localizedMessage.orEmpty(),
                )
            } catch (_: GeneralSecurityException) {
                AppSnackbar.show(appContext, R.string.tickets_cache_security_failed)
            } catch (_: SerializationException) {
                AppSnackbar.show(appContext, R.string.tickets_cache_corrupt)
            }
        }
        firstFailure?.let {
            AppSnackbar.show(appContext, R.string.ticket_customer_names_load_failed, it)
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

    fun setDashboardStateIds(stateIds: Set<Long>) {
        activeCredentials?.apiBaseUrl?.let { apiBaseUrl ->
            dashboardPreferences.edit {
                putStringSet(
                    dashboardStateIdsKey(apiBaseUrl),
                    stateIds.map(Long::toString).toSet()
                )

                apply()
            }
        }

        mutableUiState.update { it.copy(dashboardStateIds = stateIds) }
    }

    fun logout(onLoggedOut: () -> Unit) {
        ticketLoadJob?.cancel()
        ticketCustomerNamesJob?.cancel()
        ticketDetailJob?.cancel()
        ticketStateUpdateJob?.cancel()
        ticketReplyJob?.cancel()
        createOptionsJob?.cancel()
        TicketNotificationWork.cancel(appContext)
        viewModelScope.launch {
            try {
                val credentials = activeCredentials
                    ?: withContext(Dispatchers.IO) { credentialsStore().load() }
                if (credentials != null && !prepareTokenRevocation(credentials)) return@launch
                withContext(Dispatchers.IO) { credentialsStore().clear() }
                notificationSettings.setEnabled(false)
                activeCredentials = null
                mutableUiState.value = AppUiState(
                    dashboardStateIds = mutableUiState.value.dashboardStateIds,
                )
                onLoggedOut()
            } catch (error: IOException) {
                AppSnackbar.show(
                    appContext,
                    R.string.credentials_clear_error,
                    error.localizedMessage.orEmpty()
                )
            }

        }
    }

    private fun readDashboardStateIds(apiBaseUrl: String?): Set<Long>? =
        apiBaseUrl?.let { dashboardPreferences.getStringSet(dashboardStateIdsKey(it), null) }
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()

    private fun dashboardStateIdsKey(apiBaseUrl: String) = "$DASHBOARD_STATE_IDS_KEY:$apiBaseUrl"

    private companion object {
        const val DASHBOARD_STATE_IDS_KEY = "visible_state_ids"
    }

    private fun ZammadUser.displayNameOrNull(): String? {
        val fullName = listOfNotNull(firstname, lastname)
            .map(String::trim)
            .filter(String::isNotEmpty)
            .joinToString(" ")
        return fullName.takeIf(String::isNotBlank)
            ?: login?.trim()?.takeIf(String::isNotBlank)
            ?: email?.trim()?.takeIf(String::isNotBlank)
    }

    fun loadCreateOptions(isRefreshing: Boolean = false) {
        val credentials = activeCredentials ?: return
        if (mutableUiState.value.isCreateOptionsLoading) return
        createOptionsJob?.cancel()
        createOptionsJob = viewModelScope.launch {
            mutableUiState.update {
                it.copy(isCreateOptionsLoading = true, isCreateOptionsRefreshing = isRefreshing)
            }
            try {
                val api = zammadApi(credentials)
                val (groupsResult, prioritiesResult, statesResult) = coroutineScope {
                    val groups = async { api.listGroupsAwait() }
                    val priorities = async { api.listTicketPrioritiesAwait() }
                    val states = async { api.listTicketStatesAwait() }
                    Triple(groups.await(), priorities.await(), states.await())
                }
                val groups =
                    (groupsResult as? ApiResult.Success)?.data?.filter { it.active != false }
                val priorities =
                    (prioritiesResult as? ApiResult.Success)?.data?.filter { it.active != false }
                val states =
                    (statesResult as? ApiResult.Success)?.data?.filter { it.active != false }
                val cached = readCachedLookups()
                val current = mutableUiState.value
                val displayedGroups = groups ?: cached?.groups ?: current.groups
                val displayedPriorities = priorities ?: cached?.priorities ?: current.priorities
                val displayedStates = states ?: cached?.states ?: current.states
                mutableUiState.update {
                    it.copy(
                        groups = displayedGroups,
                        priorities = displayedPriorities,
                        states = displayedStates,
                    )
                }
                if (groups != null && priorities != null && states != null) {
                    cacheLookups(groups, states, priorities)
                } else if (cached != null) {
                    AppSnackbar.show(appContext, R.string.ticket_form_options_cache_loaded)
                } else {
                    AppSnackbar.show(appContext, R.string.ticket_form_options_failed)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: IllegalArgumentException) {
                AppSnackbar.show(
                    appContext,
                    R.string.api_configuration_invalid,
                    error.localizedMessage.orEmpty()
                )
            } catch (_: IllegalStateException) {
                AppSnackbar.show(appContext, R.string.api_configuration_missing)
            } finally {
                mutableUiState.update {
                    it.copy(isCreateOptionsLoading = false, isCreateOptionsRefreshing = false)
                }
            }
        }
    }

    fun refreshCreateOptions() {
        loadCreateOptions(isRefreshing = true)
    }

    fun refreshTickets() {
        val credentials = activeCredentials ?: return
        if (mutableUiState.value.isTicketsLoading) return
        loadTickets(credentials, isRefreshing = true)
    }

    fun createTicket(request: ZammadTicketCreateRequest, onCreated: (ZammadTicket) -> Unit) {
        val credentials = activeCredentials ?: return
        if (mutableUiState.value.isCreatingTicket) return
        mutableUiState.update { it.copy(isCreatingTicket = true) }
        viewModelScope.launch {
            try {
                when (val result = zammadApi(credentials).createTicketAwait(request)) {
                    is ApiResult.Success -> {
                        val updatedTickets = (listOf(result.data) + mutableUiState.value.tickets)
                            .distinctBy(ZammadTicket::id)
                        mutableUiState.update { it.copy(tickets = updatedTickets) }
                        cacheTickets(updatedTickets)
                        ticketCustomerNamesJob?.cancel()
                        ticketCustomerNamesJob = viewModelScope.launch {
                            loadTicketCustomerNames(
                                credentials,
                                zammadApi(credentials),
                                listOf(result.data),
                            )
                        }
                        AppSnackbar.show(
                            appContext,
                            R.string.ticket_create_success,
                            result.data.number ?: result.data.id.toString(),
                        )
                        onCreated(result.data)
                    }

                    is ApiResult.Failure -> AppSnackbar.show(
                        appContext,
                        R.string.ticket_create_failed,
                        result.error.message,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: IllegalArgumentException) {
                AppSnackbar.show(
                    appContext,
                    R.string.api_configuration_invalid,
                    error.localizedMessage.orEmpty()
                )
            } catch (_: IllegalStateException) {
                AppSnackbar.show(appContext, R.string.api_configuration_missing)
            } finally {
                mutableUiState.update { it.copy(isCreatingTicket = false) }
            }
        }
    }

    fun loadTicketDetail(ticketId: Long) {
        val credentials = activeCredentials ?: return
        val cachedTicket = mutableUiState.value.tickets.firstOrNull { it.id == ticketId }
        ticketDetailJob?.cancel()
        mutableUiState.update {
            it.copy(
                selectedTicket = cachedTicket,
                ticketArticles = emptyList(),
                isTicketDetailLoading = true,
            )
        }
        ticketDetailJob = viewModelScope.launch {
            try {
                val api = zammadApi(credentials)
                val (ticketResult, articlesResult) = coroutineScope {
                    val ticket = async { api.getTicketAwait(ticketId) }
                    val articles = async { api.listTicketArticlesAwait(ticketId) }
                    ticket.await() to articles.await()
                }
                when (ticketResult) {
                    is ApiResult.Success -> mutableUiState.update {
                        it.copy(selectedTicket = ticketResult.data)
                    }

                    is ApiResult.Failure -> AppSnackbar.show(
                        appContext,
                        R.string.ticket_details_load_failed,
                        ticketResult.error.message,
                    )
                }
                when (articlesResult) {
                    is ApiResult.Success -> mutableUiState.update { state ->
                        state.copy(
                            ticketArticles = articlesResult.data.sortedBy {
                                it.createdAt.orEmpty()
                            },
                        )
                    }

                    is ApiResult.Failure -> AppSnackbar.show(
                        appContext,
                        R.string.ticket_conversation_load_failed,
                        articlesResult.error.message,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: IllegalArgumentException) {
                AppSnackbar.show(
                    appContext,
                    R.string.api_configuration_invalid,
                    error.localizedMessage.orEmpty(),
                )
            } catch (_: IllegalStateException) {
                AppSnackbar.show(appContext, R.string.api_configuration_missing)
            } finally {
                mutableUiState.update { it.copy(isTicketDetailLoading = false) }
            }
        }
    }

    fun updateTicketState(ticketId: Long, stateName: String) {
        val credentials = activeCredentials ?: return
        if (stateName.isBlank() || mutableUiState.value.isUpdatingTicket) return
        ticketStateUpdateJob?.cancel()
        mutableUiState.update { it.copy(isUpdatingTicket = true) }
        ticketStateUpdateJob = viewModelScope.launch {
            try {
                when (
                    val result = zammadApi(credentials).updateTicketAwait(
                        ticketId,
                        ZammadTicketUpdateRequest(state = stateName),
                    )
                ) {
                    is ApiResult.Success -> {
                        val updatedTickets = mutableUiState.value.tickets.map { ticket ->
                            if (ticket.id == ticketId) result.data else ticket
                        }
                        mutableUiState.update {
                            it.copy(
                                selectedTicket = result.data,
                                tickets = updatedTickets,
                            )
                        }
                        cacheTickets(updatedTickets)
                        AppSnackbar.show(
                            appContext,
                            R.string.ticket_state_update_success,
                            stateName,
                        )
                    }

                    is ApiResult.Failure -> AppSnackbar.show(
                        appContext,
                        R.string.ticket_state_update_failed,
                        result.error.message,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: IllegalArgumentException) {
                AppSnackbar.show(
                    appContext,
                    R.string.api_configuration_invalid,
                    error.localizedMessage.orEmpty(),
                )
            } catch (_: IllegalStateException) {
                AppSnackbar.show(appContext, R.string.api_configuration_missing)
            } finally {
                mutableUiState.update { it.copy(isUpdatingTicket = false) }
            }
        }
    }

    fun sendTicketReply(ticketId: Long, body: String, onSent: () -> Unit) {
        val credentials = activeCredentials ?: return
        if (body.isBlank() || mutableUiState.value.isSendingTicketReply) return
        ticketReplyJob?.cancel()
        mutableUiState.update { it.copy(isSendingTicketReply = true) }
        ticketReplyJob = viewModelScope.launch {
            try {
                when (
                    val result = zammadApi(credentials).createTicketArticleAwait(
                        ZammadArticleCreateRequest(
                            ticketId = ticketId,
                            body = body.trim().toHtmlFromMarkdown(),
                            contentType = "text/html",
                            type = "note",
                            sender = "Agent",
                            internal = false,
                        ),
                    )
                ) {
                    is ApiResult.Success -> {
                        mutableUiState.update { current ->
                            current.copy(
                                ticketArticles = (current.ticketArticles + result.data)
                                    .distinctBy(ZammadTicketArticle::id)
                                    .sortedBy { it.createdAt.orEmpty() },
                            )
                        }
                        AppSnackbar.show(appContext, R.string.ticket_reply_sent)
                        onSent()
                    }

                    is ApiResult.Failure -> AppSnackbar.show(
                        appContext,
                        R.string.ticket_reply_failed,
                        result.error.message,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: IllegalArgumentException) {
                AppSnackbar.show(
                    appContext,
                    R.string.api_configuration_invalid,
                    error.localizedMessage.orEmpty(),
                )
            } catch (_: IllegalStateException) {
                AppSnackbar.show(appContext, R.string.api_configuration_missing)
            } finally {
                mutableUiState.update { it.copy(isSendingTicketReply = false) }
            }
        }
    }

    private suspend fun authenticate(
        loginCredentials: ZammadLoginCredentials,
    ): ApiResult<Pair<ZammadCredentials, ZammadUser>> {
        val tokenName = ZammadAccessTokenName.create()
        val apiBaseUrl = ApiConfigStore(appContext).getApiBaseUrl()
            ?: error("Configure the API base URL before creating an access token.")
        return when (
            val tokenResult = zammadApi(loginCredentials, apiBaseUrl)
                .createAccessTokenAwait(newAccessTokenRequest(tokenName))
        ) {
            is ApiResult.Failure -> tokenResult
            is ApiResult.Success -> {
                val session = ZammadCredentials(
                    username = loginCredentials.username,
                    accessToken = tokenResult.data.token,
                    accessTokenName = tokenName,
                    apiBaseUrl = apiBaseUrl,
                )
                when (val userResult = zammadApi(session).getCurrentUserAwait()) {
                    is ApiResult.Success -> ApiResult.Success(session to userResult.data)
                    is ApiResult.Failure -> userResult
                }
            }
        }
    }

    private fun newAccessTokenRequest(tokenName: String) =
        ZammadAccessTokenPolicy.appToken(tokenName)

    private fun credentialsStore() = EncryptedZammadCredentialsStore(appContext)

    private suspend fun prepareTokenRevocation(credentials: ZammadCredentials): Boolean {
        val token = credentials.accessToken ?: return true
        val tokenName = credentials.accessTokenName ?: ZammadAccessTokenName.LEGACY_APP_TOKEN_NAME
        val isLegacyToken = credentials.accessTokenName.isNullOrBlank()
        val apiBaseUrl = credentials.apiBaseUrl ?: ApiConfigStore(appContext).getApiBaseUrl()
        if (apiBaseUrl == null) {
            AppSnackbar.show(appContext, R.string.api_configuration_missing)
            return false
        }
        when (val result = zammadApi(credentials).revokeAccessTokenNamedAwait(tokenName)) {
            is ApiResult.Success -> return true
            is ApiResult.Failure -> {
                if (isLegacyToken && result.error.statusCode == 409) {
                    AppSnackbar.show(appContext, R.string.logout_legacy_token_untracked)
                    return true
                }
                val pendingRevocation = PendingZammadTokenRevocation(
                    apiBaseUrl = apiBaseUrl,
                    accessToken = token,
                    tokenName = tokenName,
                )
                try {
                    withContext(Dispatchers.IO) {
                        credentialsStore().enqueueTokenRevocation(pendingRevocation)
                    }
                } catch (_: IOException) {
                    AppSnackbar.show(appContext, R.string.logout_token_revocation_storage_failed)
                    return false
                } catch (_: GeneralSecurityException) {
                    AppSnackbar.show(appContext, R.string.logout_token_revocation_storage_failed)
                    return false
                } catch (_: SerializationException) {
                    AppSnackbar.show(appContext, R.string.logout_token_revocation_storage_failed)
                    return false
                }
                ZammadTokenRevocationWork.schedule(appContext, pendingRevocation)
                AppSnackbar.show(appContext, R.string.logout_token_revocation_pending)
                return true
            }
        }
    }

    private suspend fun schedulePendingTokenRevocations(store: EncryptedZammadCredentialsStore) {
        try {
            withContext(Dispatchers.IO) { store.pendingTokenRevocations() }
                .forEach { ZammadTokenRevocationWork.schedule(appContext, it) }
        } catch (_: IOException) {
            AppSnackbar.show(appContext, R.string.logout_token_revocation_read_failed)
        } catch (_: GeneralSecurityException) {
            AppSnackbar.show(appContext, R.string.logout_token_revocation_read_failed)
        } catch (_: SerializationException) {
            AppSnackbar.show(appContext, R.string.logout_token_revocation_read_failed)
        }
    }

    private suspend fun initializeStoredSettings() {
        try {
            val store = credentialsStore()
            val savedCredentials = withContext(Dispatchers.IO) { store.load() }
            schedulePendingTokenRevocations(store)
            val hasStoredCredentials = savedCredentials != null
            val notificationsEnabled = hasStoredCredentials && notificationSettings.isEnabled()
            if (!hasStoredCredentials) notificationSettings.setEnabled(false)
            mutableUiState.update {
                it.copy(
                    hasStoredCredentials = hasStoredCredentials,
                    notificationsEnabled = notificationsEnabled,
                    isAuthenticating = hasStoredCredentials,
                    isTicketsLoading = hasStoredCredentials,
                )
            }
            if (notificationsEnabled) TicketNotificationWork.schedule(appContext)
            else TicketNotificationWork.cancel(appContext)
            savedCredentials?.let { restoreSavedSession(it) }
        } catch (error: IOException) {
            mutableUiState.update { it.copy(isAuthenticating = false, isTicketsLoading = false) }
            AppSnackbar.show(
                appContext,
                R.string.saved_session_read_error,
                error.localizedMessage.orEmpty()
            )
        } catch (_: GeneralSecurityException) {
            mutableUiState.update { it.copy(isAuthenticating = false, isTicketsLoading = false) }
            AppSnackbar.show(appContext, R.string.saved_session_security_error)
        } catch (_: SerializationException) {
            notificationSettings.setEnabled(false)
            mutableUiState.update { it.copy(isAuthenticating = false, isTicketsLoading = false) }
            AppSnackbar.show(appContext, R.string.saved_session_corrupt)
        } finally {
            mutableUiState.update { it.copy(isInitializing = false) }
        }
    }

    private suspend fun restoreSavedSession(credentials: ZammadCredentials) {
        try {
            val apiBaseUrl = credentials.apiBaseUrl ?: ApiConfigStore(appContext).getApiBaseUrl()
            ?: error("Configure the API base URL before restoring the session.")
            val session = if (!credentials.accessToken.isNullOrBlank()) {
                if (credentials.apiBaseUrl == null) {
                    credentials.copy(apiBaseUrl = apiBaseUrl).also { migrated ->
                        withContext(Dispatchers.IO) { credentialsStore().save(migrated) }
                    }
                } else {
                    credentials
                }
            } else {
                val password = credentials.legacyPassword
                if (password.isNullOrBlank()) {
                    mutableUiState.update {
                        it.copy(
                            isAuthenticating = false,
                            isTicketsLoading = false
                        )
                    }
                    AppSnackbar.show(appContext, R.string.saved_session_corrupt)
                    return
                }
                val tokenName = ZammadAccessTokenName.create()
                when (val tokenResult = zammadApi(
                    ZammadLoginCredentials(credentials.username, password),
                    apiBaseUrl,
                ).createAccessTokenAwait(newAccessTokenRequest(tokenName))) {
                    is ApiResult.Success -> credentials.withAccessToken(
                        tokenResult.data.token,
                        tokenName,
                        apiBaseUrl
                    ).also { migrated ->
                        withContext(Dispatchers.IO) { credentialsStore().save(migrated) }
                    }

                    is ApiResult.Failure -> {
                        if (tokenResult.error.type == ApiError.Type.Network) {
                            loadCachedSession(
                                credentials.username,
                                tokenResult.error.message,
                                apiBaseUrl
                            )
                        } else {
                            mutableUiState.update {
                                it.copy(
                                    isAuthenticating = false,
                                    isTicketsLoading = false
                                )
                            }
                            AppSnackbar.show(
                                appContext,
                                R.string.login_failed,
                                tokenResult.error.message
                            )
                        }
                        return
                    }
                }
            }
            activeCredentials = session
            mutableUiState.update {
                it.copy(dashboardStateIds = readDashboardStateIds(session.apiBaseUrl))
            }
            when (val result = zammadApi(session).getCurrentUserAwait()) {
                is ApiResult.Success -> {
                    mutableUiState.update {
                        it.copy(currentUser = result.data, isAuthenticating = false)
                    }
                    cacheUser(session.username, result.data)
                    loadTickets(session)
                }

                is ApiResult.Failure -> {
                    if (result.error.type == ApiError.Type.Network) {
                        loadCachedSession(
                            session.username,
                            result.error.message,
                            session.apiBaseUrl
                        )
                    } else {
                        mutableUiState.update {
                            it.copy(
                                isAuthenticating = false,
                                isTicketsLoading = false
                            )
                        }
                        AppSnackbar.show(appContext, R.string.login_failed, result.error.message)
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: IllegalArgumentException) {
            mutableUiState.update { it.copy(isAuthenticating = false, isTicketsLoading = false) }
            AppSnackbar.show(
                appContext,
                R.string.api_configuration_invalid,
                error.localizedMessage.orEmpty()
            )
        } catch (_: IllegalStateException) {
            mutableUiState.update { it.copy(isAuthenticating = false, isTicketsLoading = false) }
            AppSnackbar.show(appContext, R.string.api_configuration_missing)
        }
    }

    private suspend fun loadCachedSession(
        username: String,
        apiError: String,
        sessionBaseUrl: String? = null
    ) {
        val apiBaseUrl = sessionBaseUrl ?: activeCredentials?.apiBaseUrl ?: ApiConfigStore(
            appContext
        ).getApiBaseUrl()
        if (apiBaseUrl == null) {
            mutableUiState.update { it.copy(isAuthenticating = false, isTicketsLoading = false) }
            return
        }
        try {
            val cached = withContext(Dispatchers.IO) {
                val cache = TicketCacheStore(appContext)
                val user = cache.loadUser(apiBaseUrl, username) ?: return@withContext null
                val tickets = cache.loadTickets(apiBaseUrl, user.id) ?: return@withContext null
                Triple(user, tickets, cache.loadLookups(apiBaseUrl, user.id))
            }
            if (cached == null) {
                mutableUiState.update {
                    it.copy(
                        isAuthenticating = false,
                        isTicketsLoading = false
                    )
                }
                AppSnackbar.show(appContext, R.string.login_failed, apiError)
                return
            }
            mutableUiState.update {
                it.copy(
                    currentUser = cached.first,
                    tickets = cached.second,
                    dashboardStateIds = readDashboardStateIds(apiBaseUrl),
                    groups = cached.third?.groups.orEmpty(),
                    states = cached.third?.states.orEmpty(),
                    priorities = cached.third?.priorities.orEmpty(),
                    isAuthenticating = false,
                    isTicketsLoading = false,
                )
            }
            AppSnackbar.show(appContext, R.string.tickets_offline_cache_loaded)
        } catch (error: IOException) {
            mutableUiState.update { it.copy(isAuthenticating = false, isTicketsLoading = false) }
            AppSnackbar.show(
                appContext,
                R.string.tickets_cache_read_failed,
                error.localizedMessage.orEmpty()
            )
        } catch (_: GeneralSecurityException) {
            mutableUiState.update { it.copy(isAuthenticating = false, isTicketsLoading = false) }
            AppSnackbar.show(appContext, R.string.tickets_cache_security_failed)
        } catch (_: SerializationException) {
            mutableUiState.update { it.copy(isAuthenticating = false, isTicketsLoading = false) }
            AppSnackbar.show(appContext, R.string.tickets_cache_corrupt)
        }
    }

    private fun loadTickets(credentials: ZammadCredentials, isRefreshing: Boolean = false) {
        ticketLoadJob?.cancel()
        ticketCustomerNamesJob?.cancel()
        ticketLoadJob = viewModelScope.launch {
            mutableUiState.update {
                it.copy(isTicketsLoading = true, isTicketsRefreshing = isRefreshing)
            }
            try {
                val api = zammadApi(credentials)
                val (ticketResult, statesResult, prioritiesResult) = coroutineScope {
                    val tickets = async { api.listAllTicketsAwait() }
                    val states = async { api.listTicketStatesAwait() }
                    val priorities = async { api.listTicketPrioritiesAwait() }
                    Triple(tickets.await(), states.await(), priorities.await())
                }
                applySuccessfulLookups(prioritiesResult, statesResult)
                if (prioritiesResult is ApiResult.Success && statesResult is ApiResult.Success) {
                    cacheLookups(
                        mutableUiState.value.groups,
                        statesResult.data.filter { it.active != false },
                        prioritiesResult.data.filter { it.active != false },
                    )
                }
                if (prioritiesResult !is ApiResult.Success || statesResult !is ApiResult.Success) {
                    applyCachedLookups()
                }
                when (ticketResult) {
                    is ApiResult.Success -> {
                        val sortedTickets = ticketResult.data.sortedByDescending {
                            it.updatedAt ?: it.createdAt.orEmpty()
                        }
                        mutableUiState.update { it.copy(tickets = sortedTickets) }
                        cacheTickets(sortedTickets)
                        ticketCustomerNamesJob = viewModelScope.launch {
                            loadTicketCustomerNames(credentials, api, sortedTickets)
                        }
                    }

                    is ApiResult.Failure -> loadCachedTickets(ticketResult.error.message)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: IllegalArgumentException) {
                AppSnackbar.show(
                    appContext,
                    R.string.api_configuration_invalid,
                    error.localizedMessage.orEmpty()
                )
            } catch (_: IllegalStateException) {
                AppSnackbar.show(appContext, R.string.api_configuration_missing)
            } finally {
                mutableUiState.update {
                    it.copy(isTicketsLoading = false, isTicketsRefreshing = false)
                }
            }
        }
    }

    private suspend fun loadCachedTickets(apiError: String) {
        val userId = mutableUiState.value.currentUser?.id ?: return
        val apiBaseUrl = activeCredentials?.apiBaseUrl ?: ApiConfigStore(appContext).getApiBaseUrl()
        ?: throw IllegalStateException("Configure the API base URL before reading cached tickets.")
        try {
            val (tickets, lookups) = withContext(Dispatchers.IO) {
                val cache = TicketCacheStore(appContext)
                cache.loadTickets(apiBaseUrl, userId) to cache.loadLookups(apiBaseUrl, userId)
            }
            if (tickets != null) {
                mutableUiState.update {
                    it.copy(
                        tickets = tickets,
                        groups = lookups?.groups ?: it.groups,
                        states = lookups?.states ?: it.states,
                        priorities = lookups?.priorities ?: it.priorities,
                    )
                }
                AppSnackbar.show(appContext, R.string.tickets_cache_fallback, apiError)
            } else {
                AppSnackbar.show(appContext, R.string.tickets_load_failed, apiError)
            }
        } catch (error: IOException) {
            AppSnackbar.show(
                appContext,
                R.string.tickets_cache_read_failed,
                error.localizedMessage.orEmpty()
            )
        } catch (_: GeneralSecurityException) {
            AppSnackbar.show(appContext, R.string.tickets_cache_security_failed)
        } catch (_: SerializationException) {
            AppSnackbar.show(appContext, R.string.tickets_cache_corrupt)
        }
    }

    private suspend fun cacheUser(username: String, user: ZammadUser) {
        val apiBaseUrl =
            activeCredentials?.apiBaseUrl ?: ApiConfigStore(appContext).getApiBaseUrl() ?: return
        try {
            withContext(Dispatchers.IO) {
                TicketCacheStore(appContext).saveUser(apiBaseUrl, username, user)
            }
        } catch (error: IOException) {
            AppSnackbar.show(
                appContext,
                R.string.tickets_cache_write_failed,
                error.localizedMessage.orEmpty()
            )
        } catch (_: GeneralSecurityException) {
            AppSnackbar.show(appContext, R.string.tickets_cache_security_failed)
        } catch (_: SerializationException) {
            AppSnackbar.show(appContext, R.string.tickets_cache_corrupt)
        }
    }

    private suspend fun cacheTickets(tickets: List<ZammadTicket>) {
        val userId = mutableUiState.value.currentUser?.id ?: return
        val apiBaseUrl =
            activeCredentials?.apiBaseUrl ?: ApiConfigStore(appContext).getApiBaseUrl() ?: return
        try {
            withContext(Dispatchers.IO) {
                TicketCacheStore(appContext).saveTickets(apiBaseUrl, userId, tickets)
            }
        } catch (error: IOException) {
            AppSnackbar.show(
                appContext,
                R.string.tickets_cache_write_failed,
                error.localizedMessage.orEmpty()
            )
        } catch (_: GeneralSecurityException) {
            AppSnackbar.show(appContext, R.string.tickets_cache_security_failed)
        } catch (_: SerializationException) {
            AppSnackbar.show(appContext, R.string.tickets_cache_corrupt)
        }
    }

    private suspend fun cacheLookups(
        groups: List<ZammadGroup>,
        states: List<ZammadTicketState>,
        priorities: List<ZammadTicketPriority>,
    ) {
        val userId = mutableUiState.value.currentUser?.id ?: return
        val apiBaseUrl =
            activeCredentials?.apiBaseUrl ?: ApiConfigStore(appContext).getApiBaseUrl() ?: return
        try {
            withContext(Dispatchers.IO) {
                val cache = TicketCacheStore(appContext)
                val previous = cache.loadLookups(apiBaseUrl, userId)
                cache.saveLookups(
                    apiBaseUrl,
                    userId,
                    CachedTicketLookups(
                        groups = groups.ifEmpty { previous?.groups.orEmpty() },
                        states = states.ifEmpty { previous?.states.orEmpty() },
                        priorities = priorities.ifEmpty { previous?.priorities.orEmpty() },
                    ),
                )
            }
        } catch (error: IOException) {
            AppSnackbar.show(
                appContext,
                R.string.tickets_cache_write_failed,
                error.localizedMessage.orEmpty()
            )
        } catch (_: GeneralSecurityException) {
            AppSnackbar.show(appContext, R.string.tickets_cache_security_failed)
        } catch (_: SerializationException) {
            AppSnackbar.show(appContext, R.string.tickets_cache_corrupt)
        }
    }

    private suspend fun readCachedLookups(): CachedTicketLookups? {
        val userId = mutableUiState.value.currentUser?.id ?: return null
        val apiBaseUrl = activeCredentials?.apiBaseUrl ?: ApiConfigStore(appContext).getApiBaseUrl()
        ?: return null
        return try {
            withContext(Dispatchers.IO) {
                TicketCacheStore(appContext).loadLookups(apiBaseUrl, userId)
            }
        } catch (error: IOException) {
            AppSnackbar.show(
                appContext,
                R.string.tickets_cache_read_failed,
                error.localizedMessage.orEmpty()
            )
            null
        } catch (_: GeneralSecurityException) {
            AppSnackbar.show(appContext, R.string.tickets_cache_security_failed)
            null
        } catch (_: SerializationException) {
            AppSnackbar.show(appContext, R.string.tickets_cache_corrupt)
            null
        }
    }

    private suspend fun applyCachedLookups() {
        val cached = readCachedLookups() ?: return
        mutableUiState.update {
            it.copy(
                groups = it.groups.ifEmpty { cached.groups },
                states = it.states.ifEmpty { cached.states },
                priorities = it.priorities.ifEmpty { cached.priorities },
            )
        }
    }

    private fun applySuccessfulLookups(
        prioritiesResult: ApiResult<List<ZammadTicketPriority>>?,
        statesResult: ApiResult<List<ZammadTicketState>>?,
    ) {
        val priorities =
            (prioritiesResult as? ApiResult.Success)?.data?.filter { it.active != false }
        val states = (statesResult as? ApiResult.Success)?.data?.filter { it.active != false }
        mutableUiState.update { current ->
            current.copy(
                priorities = priorities ?: current.priorities,
                states = states ?: current.states,
            )
        }
    }

    private fun zammadApi(credentials: ZammadCredentials) = ZammadApi(
        context = appContext,
        baseUrl = credentials.apiBaseUrl,
        authorizationHeaderProvider = credentials::bearerAuthorizationHeader,
    )

    private fun zammadApi(credentials: ZammadLoginCredentials, baseUrl: String? = null) = ZammadApi(
        context = appContext,
        baseUrl = baseUrl,
        authorizationHeaderProvider = credentials::basicAuthorizationHeader,
    )
}

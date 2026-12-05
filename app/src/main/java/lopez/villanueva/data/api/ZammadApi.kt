package lopez.villanueva.data.api

import android.content.Context
import com.android.volley.Request
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import lopez.villanueva.data.serialization.AppJson

@Suppress("unused")
class ZammadApi(
    context: Context,
    accessTokenProvider: () -> String? = { null },
    authorizationHeaderProvider: () -> String? = { null },
    baseUrl: String? = null,
) {
    private val client = ApiClient(
        context = context,
        baseUrl = baseUrl ?: ApiConfigStore(context).getApiBaseUrl()
        ?: error("Configure the API base URL before creating the API client."),
        accessTokenProvider = accessTokenProvider,
        authorizationHeaderProvider = authorizationHeaderProvider,
    )

    fun getCurrentUser(callback: (ApiResult<ZammadUser>) -> Unit): Request<*> =
        client.get(
            endpoint = ZammadRoutes.CURRENT_USER,
            responseSerializer = ZammadUser.serializer(),
            callback = callback,
        )

    suspend fun getCurrentUserAwait(): ApiResult<ZammadUser> = client.getAwait(
        endpoint = ZammadRoutes.CURRENT_USER,
        responseSerializer = ZammadUser.serializer(),
    )

    suspend fun createAccessTokenAwait(
        request: ZammadAccessTokenCreateRequest,
    ): ApiResult<ZammadAccessTokenResponse> = client.postAwait(
        endpoint = ZammadRoutes.USER_ACCESS_TOKEN,
        body = request,
        bodySerializer = ZammadAccessTokenCreateRequest.serializer(),
        responseSerializer = ZammadAccessTokenResponse.serializer(),
    )

    suspend fun listAccessTokensAwait(): ApiResult<ZammadAccessTokenListResponse> = client.getAwait(
        endpoint = ZammadRoutes.USER_ACCESS_TOKEN,
        responseSerializer = ZammadAccessTokenListResponse.serializer(),
    )

    suspend fun deleteAccessTokenAwait(tokenId: Long): ApiResult<JsonObject> = client.deleteAwait(
        endpoint = ZammadRoutes.userAccessToken(tokenId),
        responseSerializer = JsonObject.serializer(),
    )

    suspend fun revokeAccessTokenNamedAwait(tokenName: String): ApiResult<Unit> {
        require(tokenName.isNotBlank()) { "The Zammad access token name cannot be blank." }
        val tokens = when (val result = listAccessTokensAwait()) {
            is ApiResult.Success -> result.data.tokens
            is ApiResult.Failure -> {
                if (result.error.statusCode == 401) return ApiResult.Success(Unit)
                return result
            }
        }
        val matchingTokens = tokens.filter { it.label == tokenName }
        if (matchingTokens.isEmpty()) return ApiResult.Success(Unit)
        if (matchingTokens.size > 1) {
            return ApiResult.Failure(
                ApiError(
                    message = "Multiple Zammad access tokens share the same name; refusing to revoke an ambiguous token.",
                    statusCode = 409,
                    type = ApiError.Type.Http,
                ),
            )
        }
        return when (val result = deleteAccessTokenAwait(matchingTokens.single().id)) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Failure -> if (result.error.statusCode == 401 || result.error.statusCode == 404) {
                ApiResult.Success(Unit)
            } else {
                result
            }
        }
    }

    suspend fun validateServerAwait(): Boolean = when (val result = getCurrentUserAwait()) {
        is ApiResult.Success -> true
        is ApiResult.Failure -> isZammadAuthenticationError(result.error)
    }

    fun listUsers(callback: (ApiResult<List<ZammadUser>>) -> Unit): Request<*> =
        client.get(
            endpoint = ZammadRoutes.USERS,
            responseSerializer = ListSerializer(ZammadUser.serializer()),
            callback = callback,
        )

    suspend fun getUserAwait(userId: Long): ApiResult<ZammadUser> = client.getAwait(
        endpoint = ZammadRoutes.user(userId),
        responseSerializer = ZammadUser.serializer(),
    )

    fun listTickets(
        page: Int? = null,
        perPage: Int? = null,
        withTotalCount: Boolean? = null,
        callback: (ApiResult<List<ZammadTicket>>) -> Unit,
    ): Request<*> = client.get(
        endpoint = ZammadRoutes.ticketList(page, perPage, withTotalCount),
        responseSerializer = ListSerializer(ZammadTicket.serializer()),
        callback = callback,
    )

    suspend fun listTicketsAwait(
        page: Int? = null,
        perPage: Int? = null,
        withTotalCount: Boolean? = null,
    ): ApiResult<List<ZammadTicket>> = client.getAwait(
        endpoint = ZammadRoutes.ticketList(page, perPage, withTotalCount),
        responseSerializer = ListSerializer(ZammadTicket.serializer()),
    )

    suspend fun listAllTicketsAwait(perPage: Int = 100): ApiResult<List<ZammadTicket>> {
        require(perPage > 0) { "Per-page count must be greater than zero." }
        val allTickets = mutableListOf<ZammadTicket>()
        var page = 1
        while (true) {
            when (val result = listTicketsAwait(page = page, perPage = perPage)) {
                is ApiResult.Success -> {
                    allTickets += result.data
                    if (result.data.size < perPage) return ApiResult.Success(allTickets)
                    page++
                }

                is ApiResult.Failure -> return result
            }
        }
    }

    suspend fun createTicketAwait(request: ZammadTicketCreateRequest): ApiResult<ZammadTicket> =
        client.postAwait(
            endpoint = ZammadRoutes.TICKETS,
            body = request,
            bodySerializer = ZammadTicketCreateRequest.serializer(),
            responseSerializer = ZammadTicket.serializer(),
        )

    suspend fun listGroupsAwait(): ApiResult<List<ZammadGroup>> = client.getAwait(
        endpoint = ZammadRoutes.GROUPS,
        responseSerializer = ListSerializer(ZammadGroup.serializer()),
    )

    suspend fun listTicketPrioritiesAwait(): ApiResult<List<ZammadTicketPriority>> =
        client.getAwait(
            endpoint = ZammadRoutes.TICKET_PRIORITIES,
            responseSerializer = ListSerializer(ZammadTicketPriority.serializer()),
        )

    suspend fun listTicketStatesAwait(): ApiResult<List<ZammadTicketState>> = client.getAwait(
        endpoint = ZammadRoutes.TICKET_STATES,
        responseSerializer = ListSerializer(ZammadTicketState.serializer()),
    )

    suspend fun getTicketAwait(ticketId: Long): ApiResult<ZammadTicket> = client.getAwait(
        endpoint = ZammadRoutes.ticket(ticketId),
        responseSerializer = ZammadTicket.serializer(),
    )

    suspend fun listTicketArticlesAwait(
        ticketId: Long,
    ): ApiResult<List<ZammadTicketArticle>> = client.getAwait(
        endpoint = ZammadRoutes.ticketArticlesByTicket(ticketId),
        responseSerializer = ListSerializer(ZammadTicketArticle.serializer()),
    )

    fun searchTickets(
        query: String,
        callback: (ApiResult<List<ZammadTicket>>) -> Unit,
    ): Request<*> = client.get(
        endpoint = ZammadRoutes.ticketSearch(query),
        responseSerializer = ListSerializer(ZammadTicket.serializer()),
        callback = callback,
    )

    fun getTicket(
        ticketId: Long,
        callback: (ApiResult<ZammadTicket>) -> Unit,
    ): Request<*> = client.get(
        endpoint = ZammadRoutes.ticket(ticketId),
        responseSerializer = ZammadTicket.serializer(),
        callback = callback,
    )

    fun createTicket(
        request: ZammadTicketCreateRequest,
        callback: (ApiResult<ZammadTicket>) -> Unit,
    ): Request<*> = client.post(
        endpoint = ZammadRoutes.TICKETS,
        body = request,
        bodySerializer = ZammadTicketCreateRequest.serializer(),
        responseSerializer = ZammadTicket.serializer(),
        callback = callback,
    )

    fun updateTicket(
        ticketId: Long,
        request: ZammadTicketUpdateRequest,
        callback: (ApiResult<ZammadTicket>) -> Unit,
    ): Request<*> = client.put(
        endpoint = ZammadRoutes.ticket(ticketId),
        body = request,
        bodySerializer = ZammadTicketUpdateRequest.serializer(),
        responseSerializer = ZammadTicket.serializer(),
        callback = callback,
    )

    suspend fun updateTicketAwait(
        ticketId: Long,
        request: ZammadTicketUpdateRequest,
    ): ApiResult<ZammadTicket> = client.putAwait(
        endpoint = ZammadRoutes.ticket(ticketId),
        body = request,
        bodySerializer = ZammadTicketUpdateRequest.serializer(),
        responseSerializer = ZammadTicket.serializer(),
    )

    fun listTicketArticles(
        ticketId: Long,
        callback: (ApiResult<List<ZammadTicketArticle>>) -> Unit,
    ): Request<*> = client.get(
        endpoint = ZammadRoutes.ticketArticlesByTicket(ticketId),
        responseSerializer = ListSerializer(ZammadTicketArticle.serializer()),
        callback = callback,
    )

    fun getTicketArticle(
        articleId: Long,
        callback: (ApiResult<ZammadTicketArticle>) -> Unit,
    ): Request<*> = client.get(
        endpoint = ZammadRoutes.article(articleId),
        responseSerializer = ZammadTicketArticle.serializer(),
        callback = callback,
    )

    fun createTicketArticle(
        request: ZammadArticleCreateRequest,
        callback: (ApiResult<ZammadTicketArticle>) -> Unit,
    ): Request<*> = client.post(
        endpoint = ZammadRoutes.TICKET_ARTICLES,
        body = request,
        bodySerializer = ZammadArticleCreateRequest.serializer(),
        responseSerializer = ZammadTicketArticle.serializer(),
        callback = callback,
    )

    suspend fun createTicketArticleAwait(
        request: ZammadArticleCreateRequest,
    ): ApiResult<ZammadTicketArticle> = client.postAwait(
        endpoint = ZammadRoutes.TICKET_ARTICLES,
        body = request,
        bodySerializer = ZammadArticleCreateRequest.serializer(),
        responseSerializer = ZammadTicketArticle.serializer(),
    )

    fun listGroups(callback: (ApiResult<List<ZammadGroup>>) -> Unit): Request<*> =
        client.get(
            endpoint = ZammadRoutes.GROUPS,
            responseSerializer = ListSerializer(ZammadGroup.serializer()),
            callback = callback,
        )

    fun listTicketPriorities(
        callback: (ApiResult<List<ZammadTicketPriority>>) -> Unit,
    ): Request<*> = client.get(
        endpoint = ZammadRoutes.TICKET_PRIORITIES,
        responseSerializer = ListSerializer(ZammadTicketPriority.serializer()),
        callback = callback,
    )

    fun getTicketPriority(
        priorityId: Long,
        callback: (ApiResult<ZammadTicketPriority>) -> Unit,
    ): Request<*> = client.get(
        endpoint = ZammadRoutes.ticketPriority(priorityId),
        responseSerializer = ZammadTicketPriority.serializer(),
        callback = callback,
    )

    fun listTicketStates(
        callback: (ApiResult<List<ZammadTicketState>>) -> Unit,
    ): Request<*> = client.get(
        endpoint = ZammadRoutes.TICKET_STATES,
        responseSerializer = ListSerializer(ZammadTicketState.serializer()),
        callback = callback,
    )

    fun getTicketState(
        stateId: Long,
        callback: (ApiResult<ZammadTicketState>) -> Unit,
    ): Request<*> = client.get(
        endpoint = ZammadRoutes.ticketState(stateId),
        responseSerializer = ZammadTicketState.serializer(),
        callback = callback,
    )

    fun getGroup(
        groupId: Long,
        callback: (ApiResult<ZammadGroup>) -> Unit,
    ): Request<*> = client.get(
        endpoint = ZammadRoutes.group(groupId),
        responseSerializer = ZammadGroup.serializer(),
        callback = callback,
    )
}

internal fun isZammadAuthenticationError(error: ApiError): Boolean {
    if (error.statusCode != 401 && error.statusCode != 403) return false
    val response = try {
        AppJson.format.parseToJsonElement(error.message) as? JsonObject
    } catch (_: SerializationException) {
        return false
    }
    val errorMessage = response?.get("error") as? JsonPrimitive
    return errorMessage?.isString == true && errorMessage.content.isNotBlank()
}

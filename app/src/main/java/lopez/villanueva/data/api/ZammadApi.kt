package lopez.villanueva.data.api

import android.content.Context
import com.android.volley.Request
import kotlinx.serialization.builtins.ListSerializer

class ZammadApi(
    context: Context,
    accessTokenProvider: () -> String? = { null },
    authorizationHeaderProvider: () -> String? = { null },
) {
    private val client = ApiClient(
        context = context,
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

    fun listUsers(callback: (ApiResult<List<ZammadUser>>) -> Unit): Request<*> =
        client.get(
            endpoint = ZammadRoutes.USERS,
            responseSerializer = ListSerializer(ZammadUser.serializer()),
            callback = callback,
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

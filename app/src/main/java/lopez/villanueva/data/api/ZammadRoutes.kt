package lopez.villanueva.data.api

import java.net.URLEncoder

object ZammadRoutes {
    const val CURRENT_USER = "users/me"
    const val USER_ACCESS_TOKEN = "user_access_token"
    const val USERS = "users"
    const val TICKETS = "tickets"
    const val TICKET_ARTICLES = "ticket_articles"
    const val TICKET_PRIORITIES = "ticket_priorities"
    const val TICKET_STATES = "ticket_states"
    const val GROUPS = "groups"

    fun userAccessToken(tokenId: Long): String = "$USER_ACCESS_TOKEN/${tokenId.requireValidId()}"

    fun user(userId: Long): String = "$USERS/${userId.requireValidId()}"

    fun userImage(imageHash: String): String {
        require(imageHash.isNotBlank()) { "A Zammad user image hash cannot be blank." }
        return "$USERS/image/$imageHash"
    }

    fun ticket(ticketId: Long): String = "$TICKETS/${ticketId.requireValidId()}"

    fun ticketSearch(query: String): String {
        require(query.isNotBlank()) { "Ticket search query cannot be blank." }
        return "$TICKETS/search?query=${URLEncoder.encode(query, "UTF-8")}"
    }

    fun ticketArticlesByTicket(ticketId: Long): String =
        "$TICKET_ARTICLES/by_ticket/${ticketId.requireValidId()}"

    fun article(articleId: Long): String = "$TICKET_ARTICLES/${articleId.requireValidId()}"

    fun group(groupId: Long): String = "$GROUPS/${groupId.requireValidId()}"

    fun ticketPriority(priorityId: Long): String =
        "$TICKET_PRIORITIES/${priorityId.requireValidId()}"

    fun ticketState(stateId: Long): String = "$TICKET_STATES/${stateId.requireValidId()}"

    fun ticketList(
        page: Int? = null,
        perPage: Int? = null,
        withTotalCount: Boolean? = null,
    ): String {
        val queryParameters = buildList {
            page?.let {
                require(it > 0) { "Page must be greater than zero." }
                add("page=$it")
            }
            perPage?.let {
                require(it > 0) { "Per-page count must be greater than zero." }
                add("per_page=$it")
            }
            withTotalCount?.let { add("with_total_count=$it") }
        }
        return if (queryParameters.isEmpty()) TICKETS else "$TICKETS?${queryParameters.joinToString("&")}"
    }

    private fun Long.requireValidId(): Long {
        require(this > 0) { "Zammad resource IDs must be greater than zero." }
        return this
    }
}

package lopez.villanueva.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable
data class ZammadAccessTokenCreateRequest(
    val name: String,
    val permission: List<String>,
    @SerialName("expires_at") val expiresAt: String? = null,
)

object ZammadAccessTokenPolicy {
    private val appPermissions = listOf(
        "ticket",
        "ticket.agent",
        "ticket.customer",
        "user",
        "user_preferences",
        "user_preferences.access_token",
        "user_preferences.appearance",
        "user_preferences.avatar",
        "user_preferences.calendar",
        "user_preferences.device",
        "user_preferences.language",
        "user_preferences.notifications",
        "user_preferences.password",
    )

    fun appToken(name: String) = ZammadAccessTokenCreateRequest(
        name = name,
        permission = appPermissions,
    )
}

@Serializable
data class ZammadAccessTokenResponse(
    val token: String,
) {
    init {
        require(token.isNotBlank()) { "The Zammad access token cannot be blank." }
    }
}

@Serializable
data class ZammadAccessTokenListResponse(
    val tokens: List<ZammadAccessTokenMetadata>,
)

@Serializable
data class ZammadAccessTokenMetadata(
    val id: Long,
    val label: String,
)

@Serializable
data class ZammadTicket(
    val id: Long,
    val title: String,
    val number: String? = null,
    @SerialName("group_id") val groupId: Long? = null,
    @SerialName("priority_id") val priorityId: Long? = null,
    @SerialName("state_id") val stateId: Long? = null,
    @SerialName("organization_id") val organizationId: Long? = null,
    @SerialName("owner_id") val ownerId: Long? = null,
    @SerialName("customer_id") val customerId: Long? = null,
    val note: String? = null,
    @SerialName("article_count") val articleCount: Int? = null,
    @SerialName("article_ids") val articleIds: List<Long> = emptyList(),
    @SerialName("first_response_at") val firstResponseAt: String? = null,
    @SerialName("last_contact_at") val lastContactAt: String? = null,
    @SerialName("close_at") val closeAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("created_by_id") val createdById: Long? = null,
    @SerialName("updated_by_id") val updatedById: Long? = null,
    val group: String? = null,
    val organization: String? = null,
    val state: String? = null,
    val priority: String? = null,
    val owner: String? = null,
    val customer: String? = null,
    val preferences: JsonObject? = null,
)

@Serializable
data class ZammadTicketCreateRequest(
    val title: String,
    val group: String? = null,
    val customer: String? = null,
    @SerialName("customer_id") val customerId: JsonPrimitive? = null,
    val state: String? = null,
    val priority: String? = null,
    val article: ZammadArticleInput? = null,
)

@Serializable
data class ZammadTicketUpdateRequest(
    val title: String? = null,
    val group: String? = null,
    val customer: String? = null,
    @SerialName("customer_id") val customerId: JsonPrimitive? = null,
    val state: String? = null,
    val priority: String? = null,
    val article: ZammadArticleInput? = null,
)

@Serializable
data class ZammadArticleInput(
    val subject: String? = null,
    val body: String,
    @SerialName("content_type") val contentType: String? = null,
    val type: String? = null,
    val sender: String? = null,
    val internal: Boolean? = null,
    @SerialName("time_unit") val timeUnit: String? = null,
)

@Serializable
data class ZammadArticleCreateRequest(
    @SerialName("ticket_id") val ticketId: Long,
    val subject: String? = null,
    val body: String,
    @SerialName("content_type") val contentType: String? = null,
    val type: String? = null,
    val sender: String? = null,
    val internal: Boolean? = null,
    @SerialName("time_unit") val timeUnit: String? = null,
)

@Serializable
data class ZammadTicketArticle(
    val id: Long,
    @SerialName("ticket_id") val ticketId: Long,
    @SerialName("type_id") val typeId: Long? = null,
    @SerialName("sender_id") val senderId: Long? = null,
    @SerialName("from") val fromAddress: String? = null,
    val to: String? = null,
    val cc: String? = null,
    val subject: String? = null,
    val body: String? = null,
    @SerialName("content_type") val contentType: String? = null,
    val internal: Boolean? = null,
    val type: String? = null,
    val sender: String? = null,
    val attachments: List<ZammadAttachment> = emptyList(),
    @SerialName("inline_attachments") val inlineAttachments: List<ZammadAttachment> = emptyList(),
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("created_by_id") val createdById: Long? = null,
    @SerialName("updated_by_id") val updatedById: Long? = null,
    val preferences: JsonObject? = null,
)

@Serializable
data class ZammadAttachment(
    val id: Long? = null,
    val filename: String? = null,
    val size: String? = null,
    val preferences: JsonObject? = null,
)

@Serializable
data class ZammadUser(
    val id: Long,
    val login: String? = null,
    val firstname: String? = null,
    val lastname: String? = null,
    val email: String? = null,
    val department: String? = null,
    @SerialName("organization_id") val organizationId: Long? = null,
    val image: String? = null,
    val phone: String? = null,
    val mobile: String? = null,
    val active: Boolean? = null,
    val verified: Boolean? = null,
    val vip: Boolean? = null,
    val note: String? = null,
    val preferences: JsonObject? = null,
    @SerialName("role_ids") val roleIds: List<Long> = emptyList(),
    @SerialName("organization_ids") val organizationIds: List<Long> = emptyList(),
    @SerialName("group_ids") val groupIds: Map<String, List<String>> = emptyMap(),
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class ZammadGroup(
    val id: Long,
    val name: String,
    @SerialName("signature_id") val signatureId: Long? = null,
    @SerialName("email_address_id") val emailAddressId: Long? = null,
    @SerialName("assignment_timeout") val assignmentTimeout: Int? = null,
    @SerialName("follow_up_possible") val followUpPossible: String? = null,
    @SerialName("follow_up_assignment") val followUpAssignment: Boolean? = null,
    val active: Boolean? = null,
    val note: String? = null,
    @SerialName("user_ids") val userIds: List<Long> = emptyList(),
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("created_by_id") val createdById: Long? = null,
    @SerialName("updated_by_id") val updatedById: Long? = null,
)

@Serializable
data class ZammadTicketPriority(
    val id: Long,
    val name: String,
    @SerialName("default_create") val defaultCreate: Boolean? = null,
    @SerialName("ui_icon") val uiIcon: String? = null,
    @SerialName("ui_color") val uiColor: String? = null,
    val note: String? = null,
    val active: Boolean? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("created_by_id") val createdById: Long? = null,
    @SerialName("updated_by_id") val updatedById: Long? = null,
)

@Serializable
data class ZammadTicketState(
    val id: Long,
    @SerialName("state_type_id") val stateTypeId: Long,
    val name: String,
    @SerialName("next_state_id") val nextStateId: Long? = null,
    @SerialName("ignore_escalation") val ignoreEscalation: Boolean? = null,
    @SerialName("default_create") val defaultCreate: Boolean? = null,
    @SerialName("default_follow_up") val defaultFollowUp: Boolean? = null,
    val note: String? = null,
    val active: Boolean? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("created_by_id") val createdById: Long? = null,
    @SerialName("updated_by_id") val updatedById: Long? = null,
)

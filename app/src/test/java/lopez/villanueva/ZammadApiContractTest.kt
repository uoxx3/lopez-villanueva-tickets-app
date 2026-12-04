package lopez.villanueva

import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import lopez.villanueva.data.api.ApiError
import lopez.villanueva.data.api.ZammadAccessTokenCreateRequest
import lopez.villanueva.data.api.ZammadAccessTokenListResponse
import lopez.villanueva.data.api.ZammadAccessTokenPolicy
import lopez.villanueva.data.api.ZammadAccessTokenResponse
import lopez.villanueva.data.api.ZammadArticleCreateRequest
import lopez.villanueva.data.api.ZammadArticleInput
import lopez.villanueva.data.api.ZammadRoutes
import lopez.villanueva.data.api.ZammadTicket
import lopez.villanueva.data.api.ZammadTicketCreateRequest
import lopez.villanueva.data.api.ZammadTicketUpdateRequest
import lopez.villanueva.data.api.isZammadAuthenticationError
import lopez.villanueva.data.serialization.AppJson
import lopez.villanueva.data.session.PendingZammadTokenRevocation
import lopez.villanueva.data.session.ZammadAccessTokenName
import lopez.villanueva.data.session.ZammadCredentials
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZammadApiContractTest {
    @Test
    fun appJsonRoundTripsUnstructuredJson() {
        val json = """{"id":42,"metadata":{"active":true},"values":[1,"two",null]}"""

        assertEquals(json, AppJson.stringify(AppJson.parse(json)))
    }

    @Test
    fun appJsonReturnsNullForInvalidJson() {
        org.junit.Assert.assertNull(AppJson.parseOrNull("{"))
    }

    @Test
    fun publicTicketReplyAndStateUpdateUseZammadPayloads() {
        val reply = ZammadArticleCreateRequest(
            ticketId = 42,
            body = "Additional details",
            contentType = "text/plain",
            type = "note",
            sender = "Agent",
            internal = false,
        )
        val replyJson = AppJson.format.parseToJsonElement(
            AppJson.format.encodeToString(reply),
        ).jsonObject

        assertEquals("42", replyJson.getValue("ticket_id").jsonPrimitive.content)
        assertEquals("note", replyJson.getValue("type").jsonPrimitive.content)
        assertEquals("Agent", replyJson.getValue("sender").jsonPrimitive.content)
        assertEquals("false", replyJson.getValue("internal").jsonPrimitive.content)

        val update = ZammadTicketUpdateRequest(state = "open")
        val updateJson = AppJson.format.parseToJsonElement(
            AppJson.format.encodeToString(update),
        ).jsonObject
        assertEquals("open", updateJson.getValue("state").jsonPrimitive.content)
        assertFalse(updateJson.containsKey("priority"))
    }

    @Test
    fun accessTokenRouteAndRequestMatchZammadContract() {
        assertEquals("user_access_token", ZammadRoutes.USER_ACCESS_TOKEN)
        assertEquals("user_access_token/42", ZammadRoutes.userAccessToken(42))
        val request = ZammadAccessTokenCreateRequest(name = "Tickets Android", permission = emptyList())
        val payload = AppJson.format.encodeToString(ZammadAccessTokenCreateRequest.serializer(), request)
        val json = AppJson.format.parseToJsonElement(payload).jsonObject

        assertEquals("Tickets Android", json.getValue("name").jsonPrimitive.content)
        assertEquals("[]", json.getValue("permission").toString())
        assertEquals("sample-token", AppJson.format.decodeFromString<ZammadAccessTokenResponse>("""{"token":"sample-token"}""").token)
    }

    @Test
    fun accessTokenNamesAreUniqueAndUseTheAppPrefix() {
        val names = List(3) { ZammadAccessTokenName.create() }

        assertEquals(names.size, names.toSet().size)
        assertTrue(names.all { it.matches(Regex("app-android-[0-9a-f]{64}")) })
        val permissions = ZammadAccessTokenPolicy.appToken(names.first()).permission
        assertTrue(permissions.contains("ticket.agent"))
        assertTrue(permissions.contains("ticket.customer"))
        assertTrue(permissions.contains("user"))
        assertFalse(permissions.contains("admin.user"))
        assertTrue(permissions.contains("user_preferences.access_token"))
    }

    @Test
    fun accessTokenListDecodesZammadMetadata() {
        val response = AppJson.decode<ZammadAccessTokenListResponse>(
            """{"tokens":[{"id":17,"label":"app-android-test","preferences":{"permission":[]},"last_used_at":null}],"permissions":[]}""",
        )

        assertEquals(17L, response.tokens.single().id)
        assertEquals("app-android-test", response.tokens.single().label)
    }

    @Test
    fun storedSessionUsesBearerAndDoesNotPersistLegacyPassword() {
        val session = ZammadCredentials(
            username = "agent@example.com",
            accessToken = "sample-token",
            accessTokenName = "app-android-sample",
            apiBaseUrl = "https://zammad.example/api/v1",
        )
        val serialized = AppJson.encode(session)

        assertEquals("Bearer sample-token", session.bearerAuthorizationHeader())
        assertFalse(serialized.contains("password"))
        assertTrue(serialized.contains("accessToken"))
        assertTrue(serialized.contains("accessTokenName"))
    }

    @Test
    fun pendingTokenRevocationRetainsServerAndUniqueLabel() {
        val pending = PendingZammadTokenRevocation(
            apiBaseUrl = "https://zammad.example/api/v1",
            accessToken = "sample-token",
            tokenName = "app-android-sample",
        )
        val decoded = AppJson.decode<PendingZammadTokenRevocation>(AppJson.encode(pending))

        assertEquals(pending, decoded)
    }

    @Test
    fun legacyStoredCredentialsCanBeReadForTokenMigration() {
        val legacy = AppJson.decode<ZammadCredentials>(
            """{"username":"agent@example.com","password":"legacy-test-password"}""",
        )

        assertEquals("legacy-test-password", legacy.legacyPassword)
        assertEquals(null, legacy.accessToken)
    }

    @Test
    fun ticketRoutesMatchZammadApiV1Paths() {
        assertEquals("tickets", ZammadRoutes.ticketList())
        assertEquals("users/42", ZammadRoutes.user(42))
        assertEquals("users/image/avatar-hash", ZammadRoutes.userImage("avatar-hash"))
        assertEquals("tickets/42", ZammadRoutes.ticket(42))
        assertEquals("tickets/search?query=printer+failure", ZammadRoutes.ticketSearch("printer failure"))
        assertEquals("ticket_articles/by_ticket/42", ZammadRoutes.ticketArticlesByTicket(42))
        assertEquals("ticket_articles/7", ZammadRoutes.article(7))
        assertEquals("ticket_priorities/3", ZammadRoutes.ticketPriority(3))
        assertEquals("ticket_states/4", ZammadRoutes.ticketState(4))
    }

    @Test
    fun ticketListUsesDocumentedPaginationParameters() {
        assertEquals(
            "tickets?page=2&per_page=25&with_total_count=true",
            ZammadRoutes.ticketList(page = 2, perPage = 25, withTotalCount = true),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun ticketRouteRejectsNonPositiveIds() {
        ZammadRoutes.ticket(0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun userAccessTokenRouteRejectsNonPositiveIds() {
        ZammadRoutes.userAccessToken(0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun userRouteRejectsNonPositiveIds() {
        ZammadRoutes.user(0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun userImageRouteRejectsBlankHashes() {
        ZammadRoutes.userImage(" ")
    }

    @Test
    fun ticketCreationRequestContainsZammadRequiredFieldsAndInitialArticle() {
        val request = ZammadTicketCreateRequest(
            title = "Cannot sign in",
            group = "Support",
            customer = "customer@example.com",
            priority = "2 normal",
            article = ZammadArticleInput(
                subject = "Cannot sign in",
                body = "Login fails",
                contentType = "text/plain",
                type = "note",
                sender = "Customer",
                internal = false,
            ),
        )

        val payload = AppJson.format.parseToJsonElement(
            AppJson.format.encodeToString(ZammadTicketCreateRequest.serializer(), request),
        ).jsonObject
        val article = payload.getValue("article").jsonObject
        assertEquals("Support", payload.getValue("group").jsonPrimitive.content)
        assertEquals("customer@example.com", payload.getValue("customer").jsonPrimitive.content)
        assertEquals("Login fails", article.getValue("body").jsonPrimitive.content)
        assertEquals("Customer", article.getValue("sender").jsonPrimitive.content)
        assertEquals(false, article.getValue("internal").jsonPrimitive.content.toBoolean())
    }

    @Test
    fun unauthenticatedZammadApiResponseValidatesServer() {
        assertTrue(
            isZammadAuthenticationError(
                ApiError(
                    message = """{"error":"Authentication failed"}""",
                    statusCode = 401,
                    type = ApiError.Type.Http,
                ),
            ),
        )
    }

    @Test
    fun unrelatedHttpResponsesDoNotValidateServer() {
        assertFalse(
            isZammadAuthenticationError(
                ApiError(
                    message = "<html>Not found</html>",
                    statusCode = 401,
                    type = ApiError.Type.Http,
                ),
            ),
        )
        assertFalse(
            isZammadAuthenticationError(
                ApiError(
                    message = """{"error":"Not found"}""",
                    statusCode = 404,
                    type = ApiError.Type.Http,
                ),
            ),
        )
    }

    @Test
    fun ticketModelDecodesDocumentedSnakeCaseFields() {
        val ticket = AppJson.format.decodeFromString<ZammadTicket>(
            """{"id":42,"group_id":3,"priority_id":2,"state_id":1,"number":"22042","title":"Cannot sign in","customer_id":8,"owner_id":9,"created_at":"2025-01-02T03:04:05Z"}""",
        )

        assertEquals(42L, ticket.id)
        assertEquals(3L, ticket.groupId)
        assertEquals("Cannot sign in", ticket.title)
        assertEquals(8L, ticket.customerId)
        assertEquals(9L, ticket.ownerId)
        assertEquals("2025-01-02T03:04:05Z", ticket.createdAt)
    }
}

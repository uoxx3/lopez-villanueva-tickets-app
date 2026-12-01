package lopez.villanueva

import kotlinx.serialization.decodeFromString
import lopez.villanueva.data.api.ZammadRoutes
import lopez.villanueva.data.api.ZammadTicket
import lopez.villanueva.data.serialization.AppJson
import org.junit.Assert.assertEquals
import org.junit.Test

class ZammadApiContractTest {
    @Test
    fun ticketRoutesMatchZammadApiV1Paths() {
        assertEquals("tickets", ZammadRoutes.ticketList())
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

    @Test
    fun ticketModelDecodesDocumentedSnakeCaseFields() {
        val ticket = AppJson.format.decodeFromString<ZammadTicket>(
            """{"id":42,"group_id":3,"priority_id":2,"state_id":1,"number":"22042","title":"Cannot sign in","created_at":"2025-01-02T03:04:05Z"}""",
        )

        assertEquals(42L, ticket.id)
        assertEquals(3L, ticket.groupId)
        assertEquals("Cannot sign in", ticket.title)
        assertEquals("2025-01-02T03:04:05Z", ticket.createdAt)
    }
}

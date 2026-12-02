package lopez.villanueva.features.dashboard

import lopez.villanueva.data.api.ZammadTicket
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardTicketStateCountsTest {
    @Test
    fun countsEachTicketByItsExactStateWithoutInferringFromLabels() {
        val tickets = listOf(
            ZammadTicket(id = 1, title = "ID takes precedence", stateId = 10, state = "Other"),
            ZammadTicket(id = 2, title = "Name fallback", state = "Open"),
            ZammadTicket(id = 3, title = "Closed", stateId = 20, state = "Closed"),
            ZammadTicket(id = 4, title = "Unknown ID", stateId = 30, state = "Custom"),
            ZammadTicket(id = 5, title = "Unknown name", state = "custom"),
            ZammadTicket(id = 6, title = "Missing state"),
        )

        assertEquals(
            listOf(
                TicketStateCount(id = 10, name = "Open", count = 2),
                TicketStateCount(id = 20, name = "Closed", count = 1),
                TicketStateCount(id = 30, name = "Custom", count = 1),
                TicketStateCount(id = null, name = "custom", count = 1),
                TicketStateCount(id = null, name = null, count = 1),
            ),
            ticketStateCounts(tickets, mapOf(10L to "Open", 20L to "Closed")),
        )
    }

    @Test
    fun showsOnlySelectedStatesAndDefaultsToTheFirstThreeStateIds() {
        val stateNames = mapOf(
            10L to "First",
            20L to "Second",
            30L to "Third",
            40L to "Fourth",
        )
        val tickets = stateNames.map { (id, name) ->
            ZammadTicket(id = id, title = name, stateId = id, state = name)
        }

        assertEquals(
            listOf(10L, 20L, 30L),
            visibleTicketStateCounts(tickets, stateNames, null).map { it.id },
        )
        assertEquals(
            listOf(40L),
            visibleTicketStateCounts(tickets, stateNames, setOf(40L)).map { it.id },
        )
    }
}

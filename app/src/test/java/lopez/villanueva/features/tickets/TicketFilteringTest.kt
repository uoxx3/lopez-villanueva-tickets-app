package lopez.villanueva.features.tickets

import lopez.villanueva.data.api.ZammadTicket
import org.junit.Assert.assertEquals
import org.junit.Test

class TicketFilteringTest {
    @Test
    fun createdByMeUsesCustomerIdAndStateFilter() {
        val tickets = listOf(
            ZammadTicket(id = 1, title = "My ticket", customerId = 7, ownerId = 9, stateId = 2),
            ZammadTicket(id = 2, title = "Other ticket", customerId = 9, ownerId = 7, stateId = 2),
            ZammadTicket(
                id = 3,
                title = "My closed ticket",
                customerId = 7,
                ownerId = 9,
                stateId = 3
            ),
        )

        val result = filterTickets(
            tickets = tickets,
            currentUserId = 7,
            selectedScope = TicketListScope.CreatedByMe,
            isAssignableAgent = true,
            selectedStateId = 2,
        )

        assertEquals(listOf(1L), result.map(ZammadTicket::id))
    }

    @Test
    fun assignedToMeFiltersByOwnerIdAndState() {
        val tickets = listOf(
            ZammadTicket(
                id = 1,
                title = "My customer ticket",
                customerId = 7,
                ownerId = 9,
                stateId = 2
            ),
            ZammadTicket(
                id = 2,
                title = "Assigned ticket",
                customerId = 9,
                ownerId = 7,
                stateId = 2
            ),
            ZammadTicket(
                id = 3,
                title = "Assigned in another state",
                customerId = 8,
                ownerId = 7,
                stateId = 3
            ),
        )

        val result = filterTickets(
            tickets = tickets,
            currentUserId = 7,
            selectedScope = TicketListScope.AssignedToMe,
            isAssignableAgent = true,
            selectedStateId = 3,
        )

        assertEquals(listOf(3L), result.map(ZammadTicket::id))
    }

    @Test
    fun searchWorksInEveryTabByTitleAndNumber() {
        val tickets = listOf(
            ZammadTicket(
                id = 1,
                title = "Printer is offline",
                number = "37003",
                customerId = 7,
                ownerId = 8
            ),
            ZammadTicket(
                id = 2,
                title = "Cannot sign in",
                number = "37004",
                customerId = 9,
                ownerId = 7
            ),
            ZammadTicket(
                id = 3,
                title = "Disk is full",
                number = "37005",
                customerId = 8,
                ownerId = 9
            ),
        )

        val byOwnTitle = filterTickets(
            tickets = tickets,
            currentUserId = 7,
            selectedScope = TicketListScope.CreatedByMe,
            isAssignableAgent = true,
            selectedStateId = null,
            searchQuery = "PRINTER",
        )
        val byAssignedNumber = filterTickets(
            tickets = tickets,
            currentUserId = 7,
            selectedScope = TicketListScope.AssignedToMe,
            isAssignableAgent = true,
            selectedStateId = null,
            searchQuery = "#37004",
        )
        val byAllTitle = filterTickets(
            tickets = tickets,
            currentUserId = 7,
            selectedScope = TicketListScope.AllTickets,
            isAssignableAgent = true,
            selectedStateId = null,
            searchQuery = "disk",
        )
        val byAllNumber = filterTickets(
            tickets = tickets,
            currentUserId = 7,
            selectedScope = TicketListScope.AllTickets,
            isAssignableAgent = true,
            selectedStateId = null,
            searchQuery = "37003",
        )

        assertEquals(listOf(1L), byOwnTitle.map(ZammadTicket::id))
        assertEquals(listOf(2L), byAssignedNumber.map(ZammadTicket::id))
        assertEquals(listOf(3L), byAllTitle.map(ZammadTicket::id))
        assertEquals(listOf(1L), byAllNumber.map(ZammadTicket::id))
    }

    @Test
    fun nonAssignableUsersAlwaysSeeTheirOwnTickets() {
        val tickets = listOf(
            ZammadTicket(id = 1, title = "My ticket", customerId = 7, ownerId = 9),
            ZammadTicket(id = 2, title = "Assigned ticket", customerId = 9, ownerId = 7),
        )

        val result = filterTickets(
            tickets = tickets,
            currentUserId = 7,
            selectedScope = TicketListScope.AssignedToMe,
            isAssignableAgent = false,
            selectedStateId = null,
        )

        assertEquals(listOf(1L), result.map(ZammadTicket::id))
    }
}

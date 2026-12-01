package lopez.villanueva

import lopez.villanueva.data.api.ZammadTicket
import lopez.villanueva.data.notifications.TicketChangeDetector
import lopez.villanueva.data.notifications.TicketUpdateSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class TicketChangeDetectorTest {
    @Test
    fun firstSuccessfulSyncCreatesBaselineWithoutNotifications() {
        val changes = TicketChangeDetector.detect(
            TicketUpdateSnapshot(),
            listOf(ticket(id = 1, updatedAt = "2026-01-01T00:00:00Z")),
        )

        assertEquals(emptyList<Any>(), changes)
    }

    @Test
    fun laterSyncReportsNewAndUpdatedTicketsOnly() {
        val current = listOf(
            ticket(id = 1, updatedAt = "2026-01-02T00:00:00Z"),
            ticket(id = 2, updatedAt = "2026-01-02T00:00:00Z"),
            ticket(id = 3, updatedAt = "2026-01-01T00:00:00Z"),
        )

        val changes = TicketChangeDetector.detect(
            TicketUpdateSnapshot(
                initialized = true,
                updatedAtById = mapOf(
                    1L to "2026-01-01T00:00:00Z",
                    3L to "2026-01-01T00:00:00Z",
                ),
            ),
            current,
        )

        assertEquals(listOf(1L, 2L), changes.map { it.ticket.id })
        assertEquals(listOf(false, true), changes.map { it.isNew })
    }

    private fun ticket(id: Long, updatedAt: String) = ZammadTicket(
        id = id,
        title = "Ticket $id",
        updatedAt = updatedAt,
    )
}

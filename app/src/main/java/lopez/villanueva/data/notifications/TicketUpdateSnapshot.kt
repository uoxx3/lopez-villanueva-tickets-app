package lopez.villanueva.data.notifications

import android.content.Context
import androidx.core.content.edit
import lopez.villanueva.data.api.ZammadTicket
import lopez.villanueva.data.serialization.AppJson

internal data class TicketUpdateSnapshot(
    val initialized: Boolean = false,
    val updatedAtById: Map<Long, String> = emptyMap(),
)

internal data class TicketChange(
    val ticket: ZammadTicket,
    val isNew: Boolean,
)

internal object TicketChangeDetector {
    fun detect(
        previous: TicketUpdateSnapshot,
        currentTickets: List<ZammadTicket>,
    ): List<TicketChange> {
        if (!previous.initialized) return emptyList()
        return currentTickets.mapNotNull { ticket ->
            val updatedAt = ticket.updatedAt ?: ticket.createdAt ?: return@mapNotNull null
            val previousUpdatedAt = previous.updatedAtById[ticket.id]
            if (previousUpdatedAt == updatedAt) return@mapNotNull null
            TicketChange(ticket = ticket, isNew = previousUpdatedAt == null)
        }
    }

    fun snapshot(tickets: List<ZammadTicket>): TicketUpdateSnapshot = TicketUpdateSnapshot(
        initialized = true,
        updatedAtById = tickets.mapNotNull { ticket ->
            (ticket.updatedAt ?: ticket.createdAt)?.let { ticket.id to it }
        }.toMap(),
    )
}

internal class TicketUpdateSnapshotStore(context: Context) {
    private val preferences =
        context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun load(): TicketUpdateSnapshot {
        val values = preferences.getString(SNAPSHOT_KEY, null)
            ?.let { AppJson.format.decodeFromString<Map<String, String>>(it) }
            .orEmpty()
        return TicketUpdateSnapshot(
            initialized = preferences.getBoolean(INITIALIZED_KEY, false),
            updatedAtById = values.mapNotNull { (id, updatedAt) ->
                id.toLongOrNull()?.let { it to updatedAt }
            }.toMap(),
        )
    }

    fun save(snapshot: TicketUpdateSnapshot) {
        val values = snapshot.updatedAtById.mapKeys { (id, _) -> id.toString() }
        preferences.edit {
            putString(SNAPSHOT_KEY, AppJson.format.encodeToString(values))
            putBoolean(INITIALIZED_KEY, snapshot.initialized)
            apply()
        }
    }

    private companion object {
        const val PREFERENCES = "ticket_notification_state"
        const val SNAPSHOT_KEY = "ticket_updated_at_by_id"
        const val INITIALIZED_KEY = "ticket_snapshot_initialized"
    }
}

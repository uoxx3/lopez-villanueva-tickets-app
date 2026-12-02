package lopez.villanueva.features.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lopez.villanueva.R
import lopez.villanueva.components.AppPrimaryButton
import lopez.villanueva.components.AppTopBar
import lopez.villanueva.components.DashboardSkeleton
import lopez.villanueva.data.api.ZammadTicket
import lopez.villanueva.data.api.ZammadUser

@Composable
fun DashboardScreen(
    onCreateTicket: () -> Unit,
    tickets: List<ZammadTicket>,
    currentUser: ZammadUser?,
    stateNames: Map<Long, String>,
    priorityNames: Map<Long, String>,
    visibleStateIds: Set<Long>? = null,
    isLoading: Boolean = false,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onTicketClick: (Long) -> Unit = {},
) {
    if (isLoading && !isRefreshing) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppTopBar(title = stringResource(R.string.dashboard_title))
            DashboardSkeleton(modifier = Modifier.weight(1f))
        }
    } else {
        val stateCounts = visibleTicketStateCounts(tickets, stateNames, visibleStateIds)
        val hasOddStateCount = stateCounts.size % 2 != 0

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item { AppTopBar(title = stringResource(R.string.dashboard_title)) }
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        val firstName = currentUser?.firstname
                        Text(
                            text = if (firstName.isNullOrBlank()) {
                                stringResource(R.string.dashboard_greeting)
                            } else {
                                stringResource(R.string.dashboard_greeting_named, firstName)
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            stringResource(R.string.dashboard_subtitle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            stringResource(R.string.dashboard_ticket_states),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        stateCounts.chunked(2).forEachIndexed { rowIndex, rowStates ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                rowStates.forEachIndexed { columnIndex, stateCount ->
                                    val (containerColor, contentColor) =
                                        when ((rowIndex * 2 + columnIndex) % 4) {
                                            0 -> MaterialTheme.colorScheme.primaryContainer to
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            1 -> MaterialTheme.colorScheme.secondaryContainer to
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            2 -> MaterialTheme.colorScheme.tertiaryContainer to
                                                MaterialTheme.colorScheme.onTertiaryContainer
                                            else -> MaterialTheme.colorScheme.errorContainer to
                                                MaterialTheme.colorScheme.onErrorContainer
                                        }
                                    StatCard(
                                        title = stateCount.name
                                            ?: stringResource(R.string.ticket_status_missing),
                                        value = stateCount.count.toString(),
                                        containerColor = containerColor,
                                        contentColor = contentColor,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (rowStates.size == 1 && hasOddStateCount) {
                                    StatCard(
                                        title = stringResource(R.string.dashboard_total_tickets),
                                        value = tickets.size.toString(),
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        if (!hasOddStateCount) {
                            StatCard(
                                title = stringResource(R.string.dashboard_total_tickets),
                                value = tickets.size.toString(),
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        AppPrimaryButton(
                            text = stringResource(R.string.dashboard_create_ticket),
                            onClick = onCreateTicket,
                            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        )
                        Text(
                            stringResource(R.string.dashboard_recent_activity),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (tickets.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.dashboard_empty_activity),
                            modifier = Modifier.padding(horizontal = 20.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(tickets.take(3), key = { it.id }) { ticket ->
                        Card(
                            onClick = { onTicketClick(ticket.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(ticket.title, fontWeight = FontWeight.SemiBold)
                                val stateName = ticket.stateId?.let(stateNames::get) ?: ticket.state
                                    ?: stringResource(R.string.ticket_status_missing)
                                val priorityName =
                                    ticket.priority ?: ticket.priorityId?.let(priorityNames::get)
                                Text(
                                    "${ticket.number ?: "#${ticket.id}"} · $stateName" +
                                            (priorityName?.let { " · $it" } ?: ""),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal data class TicketStateCount(
    val id: Long?,
    val name: String?,
    val count: Int,
)

internal fun ticketStateCounts(
    tickets: List<ZammadTicket>,
    stateNames: Map<Long, String>,
): List<TicketStateCount> {
    val stateIdsByName = stateNames.values.groupingBy { it }.eachCount()
    val knownStates = stateNames.toSortedMap().map { (stateId, stateName) ->
        val matchingTickets = tickets.count { ticket ->
            ticket.stateId == stateId || (
                ticket.stateId == null &&
                    stateIdsByName[stateName] == 1 &&
                    ticket.state == stateName
                )
        }
        TicketStateCount(stateId, stateName, matchingTickets)
    }

    val unknownIdStates = tickets.mapNotNull { ticket ->
        val stateId = ticket.stateId?.takeUnless(stateNames::containsKey) ?: return@mapNotNull null
        stateId to ticket
    }.groupBy({ it.first }, { it.second })
        .toSortedMap()
        .map { (stateId, matchingTickets) ->
            TicketStateCount(
                id = stateId,
                name = matchingTickets.firstNotNullOfOrNull { it.state } ?: "#$stateId",
                count = matchingTickets.size,
            )
        }

    val uniquelyIdentifiedStateNames = stateIdsByName
        .filterValues { it == 1 }
        .keys
    val unknownNameStates = tickets
        .filter { it.stateId == null && it.state !in uniquelyIdentifiedStateNames }
        .groupBy { it.state?.takeIf(String::isNotBlank) }
        .map { (stateName, matchingTickets) ->
            TicketStateCount(id = null, name = stateName, count = matchingTickets.size)
        }

    return knownStates + unknownIdStates + unknownNameStates
}

internal fun visibleTicketStateCounts(
    tickets: List<ZammadTicket>,
    stateNames: Map<Long, String>,
    visibleStateIds: Set<Long>?,
): List<TicketStateCount> {
    val selectedIds = visibleStateIds ?: stateNames.keys.sorted().take(3).toSet()
    return ticketStateCounts(tickets, stateNames)
        .filter { it.id?.let(selectedIds::contains) == true }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, color = contentColor, fontWeight = FontWeight.Medium)
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                color = contentColor,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

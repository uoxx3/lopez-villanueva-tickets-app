package lopez.villanueva.features.tickets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lopez.villanueva.R
import lopez.villanueva.components.AppFilterChip
import lopez.villanueva.components.AppSegmentedControl
import lopez.villanueva.components.AppTopBar
import lopez.villanueva.components.TicketListSkeleton
import lopez.villanueva.data.api.ZammadTicket

@Composable
fun TicketsScreen(
    onCreateTicket: () -> Unit,
    tickets: List<ZammadTicket>,
    stateNames: Map<Long, String>,
    priorityNames: Map<Long, String>,
    isLoading: Boolean = false,
    onTicketClick: (Long) -> Unit = {},
) {
    var selectedView by rememberSaveable { mutableStateOf("list") }
    var selectedFilter by rememberSaveable { mutableStateOf("all") }
    val listViewLabel = stringResource(R.string.tickets_view_list)
    val stateViewLabel = stringResource(R.string.tickets_view_state)
    val filteredTickets = tickets.filter { ticket ->
        when (selectedFilter) {
            "open" -> !ticket.isClosed()
            "closed" -> ticket.isClosed()
            else -> true
        }
    }.let { visibleTickets ->
        if (selectedView == "state") {
            visibleTickets.sortedBy { ticket ->
                ticket.state ?: ticket.stateId?.let(stateNames::get).orEmpty()
            }
        } else {
            visibleTickets
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(title = stringResource(R.string.tickets_title))
        AppSegmentedControl(
            options = listOf(listViewLabel, stateViewLabel),
            selectedOption = if (selectedView == "list") listViewLabel else stateViewLabel,
            onOptionSelected = { selectedView = if (it == stateViewLabel) "state" else "list" },
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "all" to R.string.tickets_filter_all,
                "open" to R.string.tickets_filter_open,
                "closed" to R.string.tickets_filter_closed,
            ).forEach { (filter, labelRes) ->
                AppFilterChip(
                    text = stringResource(labelRes),
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                )
            }
        }
        if (isLoading) {
            TicketListSkeleton(modifier = Modifier.weight(1f))
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.tickets_count, filteredTickets.size),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onCreateTicket) {
                    Text(stringResource(R.string.ticket_new))
                }
            }
            if (filteredTickets.isEmpty()) {
                Text(
                    text = stringResource(R.string.tickets_empty),
                    modifier = Modifier.padding(20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filteredTickets, key = { it.id }) { ticket ->
                        Card(
                            onClick = { onTicketClick(ticket.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    ticket.number ?: "#${ticket.id}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    ticket.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AssistChip(
                                        onClick = {},
                                        label = {
                                            Text(
                                                ticket.state ?: ticket.stateId?.let(stateNames::get)
                                                    ?: stringResource(R.string.ticket_status_missing),
                                            )
                                        },
                                    )
                                    AssistChip(
                                        onClick = {},
                                        label = {
                                            Text(
                                                ticket.priority ?: ticket.priorityId?.let(priorityNames::get)
                                                    ?: stringResource(R.string.ticket_priority_missing),
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun ZammadTicket.isClosed(): Boolean = closeAt != null

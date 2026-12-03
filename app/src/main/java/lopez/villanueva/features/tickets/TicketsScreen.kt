package lopez.villanueva.features.tickets

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import lopez.villanueva.R
import lopez.villanueva.components.AppEmptyState
import lopez.villanueva.components.AppFilterChip
import lopez.villanueva.components.AppScreenLayout
import lopez.villanueva.components.TicketCard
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
    var selectedFilter by rememberSaveable { mutableStateOf<Long?>(null) }
    val filteredTickets = tickets.filter { ticket ->
        selectedFilter == null || ticket.stateId == selectedFilter
    }

    AppScreenLayout(title = stringResource(R.string.tickets_title)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppFilterChip(
                text = stringResource(R.string.tickets_filter_all),
                selected = selectedFilter == null,
                onClick = { selectedFilter = null },
            )
            stateNames.forEach { (id, state) ->
                AppFilterChip(
                    text = state,
                    selected = selectedFilter == id,
                    onClick = { selectedFilter = id },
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
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.tickets_count, filteredTickets.size),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (filteredTickets.isEmpty()) {
                    AppEmptyState(
                        text = stringResource(R.string.tickets_empty),
                        modifier = Modifier.padding(20.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        contentPadding = PaddingValues(bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(filteredTickets, key = { it.id }) { ticket ->
                            TicketCard(
                                modifier = Modifier.fillMaxWidth(),
                                ticket = ticket,
                                onClick = { onTicketClick(ticket.id) },
                                stateNames = stateNames,
                                priorityNames = priorityNames
                            )
                        }
                    }
                }
                ExtendedFloatingActionButton(
                    onClick = onCreateTicket,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(20.dp),
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.tickets_create_ticket)) },
                )
            }
        }
    }
}

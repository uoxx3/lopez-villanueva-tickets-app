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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import lopez.villanueva.R
import lopez.villanueva.components.AppEmptyState
import lopez.villanueva.components.AppFilterChip
import lopez.villanueva.components.AppScreenLayout
import lopez.villanueva.components.TicketCard
import lopez.villanueva.components.TicketListSkeleton
import lopez.villanueva.data.api.ZammadTicket

internal enum class TicketListScope {
    CreatedByMe,
    AssignedToMe,
    AllTickets,
}

internal fun filterTickets(
    tickets: List<ZammadTicket>,
    currentUserId: Long?,
    selectedScope: TicketListScope,
    isAssignableAgent: Boolean,
    selectedStateId: Long?,
    searchQuery: String = "",
): List<ZammadTicket> {
    val userId = currentUserId ?: return emptyList()
    val scopedTickets = when {
        isAssignableAgent && selectedScope == TicketListScope.AllTickets -> tickets
        isAssignableAgent && selectedScope == TicketListScope.AssignedToMe ->
            tickets.filter { it.ownerId == userId }

        else -> tickets.filter { it.customerId == userId }
    }
    val stateFilteredTickets = selectedStateId?.let { stateId ->
        scopedTickets.filter { it.stateId == stateId }
    } ?: scopedTickets
    val query = searchQuery.trim()
    if (query.isBlank()) return stateFilteredTickets

    val numberQuery = query.removePrefix("#").trim()
    return stateFilteredTickets.filter { ticket ->
        ticket.title.contains(query, ignoreCase = true) ||
                (numberQuery.isNotBlank() && ticket.number?.contains(
                    numberQuery,
                    ignoreCase = true
                ) == true)
    }
}

@Composable
fun TicketsScreen(
    onCreateTicket: () -> Unit,
    tickets: List<ZammadTicket>,
    currentUserId: Long? = null,
    isAssignableAgent: Boolean = false,
    ticketCustomerNames: Map<Long, String> = emptyMap(),
    stateNames: Map<Long, String>,
    priorityNames: Map<Long, String>,
    isLoading: Boolean = false,
    onTicketClick: (Long) -> Unit = {},
) {
    var selectedFilter by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedScope by rememberSaveable(currentUserId, isAssignableAgent) {
        mutableStateOf(TicketListScope.CreatedByMe)
    }
    var searchQuery by rememberSaveable(currentUserId, isAssignableAgent) {
        mutableStateOf("")
    }
    var isSearchExpanded by rememberSaveable(currentUserId, isAssignableAgent) {
        mutableStateOf(false)
    }
    val filteredTickets = filterTickets(
        tickets = tickets,
        currentUserId = currentUserId,
        selectedScope = selectedScope,
        isAssignableAgent = isAssignableAgent,
        selectedStateId = selectedFilter,
        searchQuery = searchQuery,
    )

    AppScreenLayout(
        title = stringResource(R.string.tickets_title),
        titleContent = if (isSearchExpanded) {
            {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.tickets_search_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.tickets_search_label),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = stringResource(R.string.tickets_search_clear),
                                )
                            }
                        }
                    },
                )
            }
        } else {
            null
        },
        actions = {
            IconButton(
                onClick = {
                    isSearchExpanded = !isSearchExpanded
                    if (!isSearchExpanded) searchQuery = ""
                },
            ) {
                Icon(
                    imageVector = if (isSearchExpanded) Icons.Filled.Close else Icons.Filled.Search,
                    contentDescription = stringResource(
                        if (isSearchExpanded) R.string.tickets_search_close else R.string.tickets_search_label,
                    ),
                )
            }
        },
    ) {
        if (isAssignableAgent) {
            val scopes = listOf(
                TicketListScope.CreatedByMe,
                TicketListScope.AssignedToMe,
                TicketListScope.AllTickets,
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                scopes.forEachIndexed { index, scope ->
                    SegmentedButton(
                        selected = selectedScope == scope,
                        onClick = { selectedScope = scope },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = scopes.size
                        ),
                        label = {
                            val label = when (scope) {
                                TicketListScope.CreatedByMe -> R.string.tickets_tab_created_by_me
                                TicketListScope.AssignedToMe -> R.string.tickets_tab_assigned_to_me
                                TicketListScope.AllTickets -> R.string.tickets_tab_all
                            }
                            Text(
                                text = stringResource(label),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        }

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
                                currentUserId = currentUserId,
                                customerNames = ticketCustomerNames,
                                stateNames = stateNames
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

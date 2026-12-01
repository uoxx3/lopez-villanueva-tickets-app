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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import lopez.villanueva.components.AppFilterChip
import lopez.villanueva.components.AppSegmentedControl
import lopez.villanueva.components.AppTopBar
import lopez.villanueva.components.TicketListSkeleton
import lopez.villanueva.data.api.ZammadTicket

@Composable
fun TicketsScreen(
    onCreateTicket: () -> Unit,
    tickets: List<ZammadTicket>,
    isLoading: Boolean = false,
) {
    var selectedView by rememberSaveable { mutableStateOf("Lista") }
    var selectedFilter by rememberSaveable { mutableStateOf("Todos") }
    val filteredTickets = tickets.filter { ticket ->
        when (selectedFilter) {
            "Abierto" -> !ticket.isClosed()
            "Resuelto" -> ticket.isClosed()
            else -> true
        }
    }.let { visibleTickets ->
        if (selectedView == "Estado") visibleTickets.sortedBy { it.state.orEmpty() } else visibleTickets
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(title = "Mis tickets")
        AppSegmentedControl(
            options = listOf("Lista", "Estado"),
            selectedOption = selectedView,
            onOptionSelected = { selectedView = it },
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Todos", "Abierto", "Resuelto").forEach { filter ->
                AppFilterChip(
                    text = filter,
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
                Text("${filteredTickets.size} solicitudes", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = onCreateTicket) { Text("Nuevo") }
            }
            if (filteredTickets.isEmpty()) {
                Text(
                    text = "No hay tickets para mostrar.",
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
                                    AssistChip(onClick = {}, label = { Text(ticket.state ?: "Sin estado") })
                                    AssistChip(onClick = {}, label = { Text(ticket.priority ?: "Sin prioridad") })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun ZammadTicket.isClosed(): Boolean {
    val normalizedState = state?.lowercase().orEmpty()
    return normalizedState.contains("closed") || normalizedState.contains("resolved") ||
        normalizedState.contains("cerrad") || normalizedState.contains("resuelt")
}

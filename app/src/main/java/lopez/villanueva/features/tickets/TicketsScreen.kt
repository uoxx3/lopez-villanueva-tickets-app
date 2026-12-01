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
import lopez.villanueva.components.AppTopBar
import lopez.villanueva.components.AppFilterChip
import lopez.villanueva.components.AppSegmentedControl

private data class Ticket(val id: String, val title: String, val status: String, val priority: String)

@Composable
fun TicketsScreen(onCreateTicket: () -> Unit) {
    var selectedView by rememberSaveable { mutableStateOf("Lista") }
    var selectedFilter by rememberSaveable { mutableStateOf("Todos") }
    val tickets = listOf(
        Ticket("TKT-1042", "Error al iniciar sesión", "Abierto", "Alta"),
        Ticket("TKT-1041", "Solicitud de acceso", "En progreso", "Media"),
        Ticket("TKT-1038", "Actualizar perfil", "Resuelto", "Baja"),
        Ticket("TKT-1035", "Facturación duplicada", "Abierto", "Alta"),
    )
    val filteredTickets = when (selectedFilter) {
        "Abierto" -> tickets.filter { it.status == "Abierto" }
        "Resuelto" -> tickets.filter { it.status == "Resuelto" }
        else -> tickets
    }.let { visibleTickets ->
        if (selectedView == "Estado") {
            visibleTickets.sortedBy { it.status }
        } else {
            visibleTickets
        }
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
        LazyColumn(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(filteredTickets) { ticket ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(ticket.id, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(ticket.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(onClick = {}, label = { Text(ticket.status) })
                            AssistChip(onClick = {}, label = { Text(ticket.priority) })
                        }
                    }
                }
            }
        }
    }
}

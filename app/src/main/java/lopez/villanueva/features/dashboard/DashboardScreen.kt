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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    isLoading: Boolean = false,
) {
    if (isLoading) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppTopBar(title = "Resumen")
            DashboardSkeleton(modifier = Modifier.weight(1f))
        }
    } else {
        val openCount = tickets.count { !it.isClosed() }
        val closedCount = tickets.size - openCount
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { AppTopBar(title = "Resumen") }
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = currentUser?.firstname?.let { "Hola, $it" } ?: "Hola",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Aquí está el estado de tus solicitudes",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        StatCard("Abiertos", openCount.toString(), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Modifier.weight(1f))
                        StatCard("Resueltos", closedCount.toString(), MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        StatCard("Total", tickets.size.toString(), MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Modifier.weight(1f))
                    }
                    AppPrimaryButton(
                        text = "Crear nuevo ticket",
                        onClick = onCreateTicket,
                        leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    )
                    Text("Actividad reciente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            if (tickets.isEmpty()) {
                item {
                    Text(
                        "No hay actividad reciente.",
                        modifier = Modifier.padding(horizontal = 20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(tickets.take(3), key = { it.id }) { ticket ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(ticket.title, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${ticket.number ?: "#${ticket.id}"} · ${ticket.state ?: "Sin estado"}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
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
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

private fun ZammadTicket.isClosed(): Boolean {
    val normalizedState = state?.lowercase().orEmpty()
    return normalizedState.contains("closed") || normalizedState.contains("resolved") ||
        normalizedState.contains("cerrad") || normalizedState.contains("resuelt")
}

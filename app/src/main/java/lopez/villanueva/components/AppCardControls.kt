package lopez.villanueva.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import lopez.villanueva.R
import lopez.villanueva.data.api.ZammadTicket
import lopez.villanueva.data.colors.semanticDeterministicColorsFromText
import lopez.villanueva.data.colors.semanticTonalColorsFromText
import lopez.villanueva.extensions.lighten

@Composable
fun TicketCardChip(
    label: String,
    onClick: () -> Unit = {}
) {
    val isDarkTheme = isSystemInDarkTheme()
    val chipColors = remember(label, isDarkTheme) {
        semanticTonalColorsFromText(label, isDarkTheme)
    }

    AssistChip(
        onClick = onClick,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = chipColors.container,
            labelColor = chipColors.content
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.dp, Color.Unspecified),
        label = { Text(label) }
    )
}

@Preview(group = "Card Controls")
@Composable
fun TicketCard(
    modifier: Modifier = Modifier,
    ticket: ZammadTicket = ZammadTicket(id = 1L, title = "Sample Ticket"),
    onClick: () -> Unit = {},
    currentUserId: Long? = null,
    customerNames: Map<Long, String> = emptyMap(),
    stateNames: Map<Long, String> = emptyMap()
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp, 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "#${ticket.number ?: ticket.id}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val customerName = ticket.customerId?.let(customerNames::get)
                val customer = when {
                    currentUserId != null && ticket.customerId == currentUserId ->
                        stringResource(R.string.ticket_customer_me)

                    customerName != null -> customerName

                    else -> stringResource(R.string.ticket_customer_unknown)
                }
                Text(
                    text = customer,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
            // Ticket title
            Text(
                text = ticket.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            // Bottom information
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Ticket state
                TicketCardChip(
                    label = ticket.state ?: ticket.stateId?.let(stateNames::get)
                    ?: stringResource(R.string.ticket_status_missing),
                    onClick = {}
                )
            }
        }
    }
}

@Preview(group = "Card Controls")
@Composable
fun TicketCardCompact(
    modifier: Modifier = Modifier,
    ticket: ZammadTicket = ZammadTicket(id = 0xF24BL, title = "Simple Ticket"),
    onClick: () -> Unit = {},
    stateNames: Map<Long, String> = emptyMap(),
    priorityNames: Map<Long, String> = emptyMap()
) {
    val isDarkTheme = isSystemInDarkTheme()
    val ticketStateName = remember(ticket) {
        ticket.state ?: ticket.stateId?.let(stateNames::get)
    }
    val ticketPriority = remember(ticket) {
        ticket.priority ?: ticket.priorityId?.let(priorityNames::get)
    }
    val localRealState = ticketStateName ?: stringResource(R.string.ticket_status_missing)
    val deterministicColors = remember(localRealState, isDarkTheme) {
        semanticDeterministicColorsFromText(localRealState, isDarkTheme)
    }
    val tonalColors = remember(localRealState, isDarkTheme) {
        semanticTonalColorsFromText(localRealState, isDarkTheme)
    }

    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = deterministicColors.container,
            contentColor = deterministicColors.content
        ),
        border = BorderStroke(
            width = 1.dp,
            color = deterministicColors.container.lighten(0.3f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp, 6.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Card top content
            Row {
                // Ticket name
                Text(
                    text = ticket.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Card bottom content
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.Start)
            ) {
                // Ticket number/id
                Text(
                    text = "#${ticket.id}",
                    color = tonalColors.content
                )
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = tonalColors.content
                )

                // Ticket status
                Text(
                    text = ticketStateName ?: stringResource(R.string.ticket_status_missing),
                    color = tonalColors.content
                )
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = tonalColors.content
                )

                // Ticket priority
                Text(
                    text = ticketPriority ?: stringResource(R.string.ticket_priority_missing),
                    color = tonalColors.content
                )
            }
        }
    }
}
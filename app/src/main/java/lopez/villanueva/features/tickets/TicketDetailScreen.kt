package lopez.villanueva.features.tickets

import android.widget.TextView
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.noties.markwon.Markwon
import io.noties.markwon.html.HtmlPlugin
import lopez.villanueva.R
import lopez.villanueva.components.AppBackButton
import lopez.villanueva.components.AppDropdownField
import lopez.villanueva.components.AppEmptyState
import lopez.villanueva.components.AppScreenLayout
import lopez.villanueva.components.AppSectionTitle
import lopez.villanueva.data.api.ZammadTicket
import lopez.villanueva.data.api.ZammadTicketArticle
import lopez.villanueva.data.api.ZammadTicketState
import lopez.villanueva.data.api.ZammadUser
import lopez.villanueva.data.colors.deterministicColorsFromText
import java.text.DateFormat
import java.text.SimpleDateFormat

@Composable
fun TicketDetailScreen(
    onBack: () -> Unit,
    ticket: ZammadTicket?,
    articles: List<ZammadTicketArticle>,
    currentUser: ZammadUser?,
    states: List<ZammadTicketState>,
    stateNames: Map<Long, String>,
    priorityNames: Map<Long, String>,
    isLoading: Boolean,
    isUpdatingTicket: Boolean,
    isSendingReply: Boolean,
    onUpdateState: (Long, String) -> Unit,
    onSendReply: (Long, String, () -> Unit) -> Unit,
) {
    var reply by rememberSaveable(ticket?.id) { mutableStateOf("") }
    val context = LocalContext.current
    val markwon = remember(context) {
        Markwon.builder(context)
            .usePlugin(HtmlPlugin.create())
            .build()
    }

    AppScreenLayout(
        title = if (ticket?.number == null) {
            stringResource(R.string.ticket_detail_title)
        } else {
            "#${ticket.number}"
        },
        modifier = Modifier.imePadding(),
        navigationIcon = { AppBackButton(onClick = onBack) },
    ) {
        if (ticket == null && !isLoading) {
            AppEmptyState(
                text = stringResource(R.string.ticket_detail_missing),
                modifier = Modifier.padding(20.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ticket?.let { selectedTicket ->
                    item(key = "ticket_information") {
                        TicketInformationCard(
                            ticket = selectedTicket,
                            states = states,
                            stateNames = stateNames,
                            priorityNames = priorityNames,
                            isUpdating = isUpdatingTicket,
                            onUpdateState = onUpdateState,
                        )
                    }
                    item(key = "conversation_heading") {
                        AppSectionTitle(
                            text = stringResource(R.string.ticket_detail_conversation),
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }

                if (isLoading) {
                    item(key = "conversation_loading") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (articles.isEmpty()) {
                    item(key = "conversation_empty") {
                        AppEmptyState(
                            text = stringResource(R.string.ticket_detail_no_messages),
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                } else {
                    items(articles, key = ZammadTicketArticle::id) { article ->
                        ArticleMessage(
                            article = article,
                            user = currentUser,
                            markwon = markwon,
                        )
                    }
                }
            }

            // Chat section
            if (ticket != null) TicketChat(
                reply = reply,
                isSendingReply = isSendingReply,
                onValueChange = { reply = it },
                onSendReply = {
                    onSendReply(ticket.id, reply) { reply = "" }
                }
            )
        }
    }
}

@Composable
private fun TicketInformationCard(
    ticket: ZammadTicket,
    states: List<ZammadTicketState>,
    stateNames: Map<Long, String>,
    priorityNames: Map<Long, String>,
    isUpdating: Boolean,
    onUpdateState: (Long, String) -> Unit,
) {
    var selectedStateId by remember(ticket.id, ticket.stateId) {
        mutableStateOf(ticket.stateId)
    }
    val selectedState = states.firstOrNull { it.id == selectedStateId }

    Card(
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.ticket_detail_information),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                ticket.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                stringResource(R.string.ticket_detail_state),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppDropdownField(
                    value = selectedState?.name
                        ?: ticket.stateId?.let(stateNames::get)
                        ?: ticket.state
                        ?: stringResource(R.string.ticket_status_missing),
                    options = states,
                    optionLabel = ZammadTicketState::name,
                    onOptionSelected = { selectedStateId = it.id },
                    enabled = states.isNotEmpty() && !isUpdating,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        selectedState?.let { onUpdateState(ticket.id, it.name) }
                    },
                    enabled = selectedState != null &&
                            selectedState.id != ticket.stateId &&
                            !isUpdating,
                ) {
                    Text(
                        stringResource(
                            if (isUpdating) R.string.ticket_detail_state_saving
                            else R.string.ticket_detail_state_save
                        )
                    )
                }
            }
            TicketMetadata(
                label = stringResource(R.string.ticket_detail_priority),
                value = ticket.priorityId?.let(priorityNames::get)
                    ?: ticket.priority
                    ?: stringResource(R.string.ticket_priority_missing),
            )
            ticket.createdById?.let {
                TicketMetadata(
                    stringResource(R.string.ticket_detail_creator),
                    stringResource(R.string.ticket_detail_user_id, it),
                )
            }
            ticket.customer?.takeIf(String::isNotBlank)?.let {
                TicketMetadata(stringResource(R.string.ticket_detail_customer), it)
            }
            ticket.owner?.takeIf(String::isNotBlank)?.let {
                TicketMetadata(stringResource(R.string.ticket_detail_assignee), it)
            }
            ticket.group?.takeIf(String::isNotBlank)?.let {
                TicketMetadata(stringResource(R.string.ticket_detail_group), it)
            }
        }
    }
}

@Composable
private fun TicketMetadata(label: String, value: String) {
    Text(
        text = stringResource(R.string.ticket_detail_metadata, label, value),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun ArticleMessage(
    article: ZammadTicketArticle,
    user: ZammadUser?,
    markwon: Markwon,
) {
    val isCurrentUser = article.createdById == user?.id ||
            (!user?.email.isNullOrBlank() && article.fromAddress.equals(
                user.email,
                ignoreCase = true
            ))
    val sender = article.fromAddress?.takeIf(String::isNotBlank)
        ?: article.sender?.takeIf(String::isNotBlank)
        ?: article.createdById?.let { stringResource(R.string.ticket_detail_user_id, it) }
        ?: stringResource(R.string.ticket_detail_unknown_sender)
    val chatColors = deterministicColorsFromText(
        seed = sender,
        isDarkTheme = isSystemInDarkTheme()
    )

    val contentColor = if (isCurrentUser) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = if (isCurrentUser) Arrangement.End else Arrangement.Start,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.9f),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = chatColors.container,
                contentColor = chatColors.content
            ),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = sender,
                    fontWeight = FontWeight.SemiBold,
                    color = chatColors.content
                )
                if (article.internal == true) {
                    Text(
                        stringResource(R.string.ticket_detail_internal_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                article.subject?.takeIf(String::isNotBlank)?.let {
                    Text(
                        text = it,
                        fontWeight = FontWeight.Medium,
                        color = chatColors.content
                    )
                }
                val body = article.body?.takeIf(String::isNotBlank)
                if (body == null) {
                    Text(
                        text = stringResource(R.string.ticket_detail_message_empty),
                        color = chatColors.content
                    )
                } else {
                    FormattedArticleBody(
                        markwon = markwon,
                        body = body,
                        color = chatColors.content
                    )
                }
                article.attachments.forEach { attachment ->
                    attachment.filename?.takeIf(String::isNotBlank)?.let {
                        Text(
                            text = stringResource(R.string.ticket_detail_attachment, it),
                            style = MaterialTheme.typography.labelMedium,
                            color = chatColors.content
                        )
                    }
                }

                article.createdAt?.takeIf(String::isNotBlank)?.let {
                    val localDate = DateFormat
                        .getInstance()
                        .parse(it)
                    val dateFormat = SimpleDateFormat("MMM d, yyyy · HH:mm")

                    Text(
                        text = dateFormat.format(localDate),
                        modifier = Modifier.align(Alignment.End),
                        style = MaterialTheme.typography.labelSmall,
                        color = chatColors.content.copy(alpha = 0.7f),
                    )
                }
            }

        }
    }
}

@Composable
private fun FormattedArticleBody(
    markwon: Markwon,
    body: String,
    color: androidx.compose.ui.graphics.Color,
) {
    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { viewContext ->
            TextView(viewContext).apply {
                textSize = 16f
                setTextColor(color.toArgb())
            }
        },
        update = { textView ->
            textView.setTextColor(color.toArgb())
            markwon.setMarkdown(textView, body)
        },
    )
}

@Composable
private fun TicketChat(
    reply: String,
    isSendingReply: Boolean,
    onValueChange: (String) -> Unit,
    onSendReply: () -> Unit
) {
    var originalHeight by remember { mutableStateOf<Int?>(null) }
    var isExpanded by remember { mutableStateOf(false) }

    val targetRadius = (if (isExpanded) 10 else 40).dp
    val animatedRadius by animateDpAsState(
        targetValue = targetRadius,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sharedCornerRadius"
    )
    val dynamicShape = RoundedCornerShape(animatedRadius)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp)
    ) {
        // Chat Input
        OutlinedTextField(
            value = reply,
            onValueChange = onValueChange,
            enabled = !isSendingReply,
            maxLines = 4,
            shape = dynamicShape,
            placeholder = {
                Text(stringResource(R.string.ticket_detail_reply_placeholder))
            },
            trailingIcon = {
                Spacer(modifier = Modifier.width(48.dp))
            },
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { size ->
                    if (originalHeight == null) {
                        originalHeight = size.height
                    }

                    isExpanded = originalHeight?.let { size.height != it } ?: false
                }
        )

        // Send Button
        Button(
            onClick = onSendReply,
            enabled = reply.isNotBlank() && !isSendingReply,
            shape = dynamicShape,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, bottom = 6.dp)
                .size(44.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = stringResource(
                    if (isSendingReply) {
                        R.string.ticket_detail_sending
                    } else {
                        R.string.ticket_detail_send
                    }
                )
            )
        }
    }
}
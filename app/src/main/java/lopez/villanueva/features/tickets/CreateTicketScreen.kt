package lopez.villanueva.features.tickets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import lopez.villanueva.R
import lopez.villanueva.components.AppBackButton
import lopez.villanueva.components.AppPrimaryButton
import lopez.villanueva.components.AppSkeletonBlock
import lopez.villanueva.components.AppTextField
import lopez.villanueva.components.AppTextInputType
import lopez.villanueva.components.AppTopBar
import lopez.villanueva.data.api.ZammadArticleInput
import lopez.villanueva.data.api.ZammadGroup
import lopez.villanueva.data.api.ZammadTicketCreateRequest
import lopez.villanueva.data.api.ZammadTicketPriority
import lopez.villanueva.data.api.ZammadTicketState
import lopez.villanueva.data.api.ZammadUser

@Composable
fun CreateTicketScreen(
    onBack: () -> Unit,
    onSubmit: (ZammadTicketCreateRequest) -> Unit,
    currentUser: ZammadUser?,
    groups: List<ZammadGroup>,
    priorities: List<ZammadTicketPriority>,
    states: List<ZammadTicketState>,
    isLoadingOptions: Boolean,
    isRefreshingOptions: Boolean,
    onRefreshOptions: () -> Unit,
    isCreating: Boolean,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var customer by rememberSaveable(currentUser?.id) {
        mutableStateOf(currentUser?.email ?: currentUser?.login.orEmpty())
    }
    var subject by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var selectedGroupId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedPriorityId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedStateId by rememberSaveable { mutableStateOf<Long?>(null) }
    var useSystemDefaultState by rememberSaveable { mutableStateOf(false) }
    val systemDefaultStateLabel = stringResource(R.string.ticket_state_default)
    var formSubmitted by rememberSaveable { mutableStateOf(false) }

    val selectedGroup = groups.firstOrNull { it.id == selectedGroupId } ?: groups.firstOrNull()
    val selectedPriority = priorities.firstOrNull { it.id == selectedPriorityId }
        ?: priorities.firstOrNull { it.defaultCreate == true }
        ?: priorities.firstOrNull()
    val selectedState = if (useSystemDefaultState) null else {
        states.firstOrNull { it.id == selectedStateId }
            ?: states.firstOrNull { it.defaultCreate == true }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        AppTopBar(
            title = stringResource(R.string.ticket_create_title),
            navigationIcon = { AppBackButton(onClick = onBack) },
        )
        PullToRefreshBox(
            isRefreshing = isRefreshingOptions,
            onRefresh = onRefreshOptions,
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AppTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = stringResource(R.string.ticket_subject_label),
                    inputType = AppTextInputType.Text,
                    required = true,
                    showErrors = formSubmitted,
                )
                AppTextField(
                    value = customer,
                    onValueChange = { customer = it },
                    label = stringResource(R.string.ticket_customer_label),
                    inputType = AppTextInputType.Email,
                    required = true,
                    showErrors = formSubmitted,
                )

                Text(stringResource(R.string.ticket_group_label), color = MaterialTheme.colorScheme.onBackground)
                if (isLoadingOptions && groups.isEmpty() && !isRefreshingOptions) {
                    AppSkeletonBlock(Modifier.fillMaxWidth().height(56.dp))
                } else {
                    SelectionField(
                        value = selectedGroup?.name ?: stringResource(R.string.ticket_group_select),
                        options = groups.map(ZammadGroup::name),
                        enabled = groups.isNotEmpty() && !isCreating,
                        onSelected = { name -> selectedGroupId = groups.firstOrNull { it.name == name }?.id },
                    )
                }

                Text(stringResource(R.string.ticket_priority_label), color = MaterialTheme.colorScheme.onBackground)
                if (isLoadingOptions && priorities.isEmpty() && !isRefreshingOptions) {
                    AppSkeletonBlock(Modifier.fillMaxWidth().height(56.dp))
                } else {
                    SelectionField(
                        value = selectedPriority?.name ?: stringResource(R.string.ticket_priority_select),
                        options = priorities.map(ZammadTicketPriority::name),
                        enabled = priorities.isNotEmpty() && !isCreating,
                        onSelected = { name -> selectedPriorityId = priorities.firstOrNull { it.name == name }?.id },
                    )
                }

                Text(stringResource(R.string.ticket_state_label), color = MaterialTheme.colorScheme.onBackground)
                if (isLoadingOptions && states.isEmpty() && !isRefreshingOptions) {
                    AppSkeletonBlock(Modifier.fillMaxWidth().height(56.dp))
                } else {
                    SelectionField(
                        value = selectedState?.name ?: systemDefaultStateLabel,
                        options = listOf(systemDefaultStateLabel) + states.map(ZammadTicketState::name),
                        enabled = !isCreating,
                        onSelected = { name ->
                            useSystemDefaultState = name == systemDefaultStateLabel
                            selectedStateId = states.firstOrNull { it.name == name }?.id
                        },
                    )
                }

                AppTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = stringResource(R.string.ticket_article_subject_label),
                    inputType = AppTextInputType.Text,
                )
                AppTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = stringResource(R.string.ticket_description_label),
                    inputType = AppTextInputType.Text,
                    required = true,
                    showErrors = formSubmitted,
                    minLines = 5,
                    maxLines = 8,
                )
                AppPrimaryButton(
                    text = stringResource(if (isCreating) R.string.ticket_creating else R.string.ticket_create_submit),
                    enabled = !isCreating && !isLoadingOptions,
                    onClick = {
                        formSubmitted = true
                        if (title.isNotBlank() && customer.isNotBlank() && body.isNotBlank() && selectedGroup != null) {
                            onSubmit(
                                ZammadTicketCreateRequest(
                                    title = title.trim(),
                                    group = selectedGroup.name,
                                    customer = customer.trim(),
                                    priority = selectedPriority?.name,
                                    state = selectedState?.name,
                                    article = ZammadArticleInput(
                                        subject = subject.trim().ifBlank { title.trim() },
                                        body = body.trim(),
                                        contentType = "text/plain",
                                        type = "note",
                                        sender = "Customer",
                                        internal = false,
                                    ),
                                ),
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SelectionField(
    value: String,
    options: List<String>,
    enabled: Boolean,
    onSelected: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(value)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

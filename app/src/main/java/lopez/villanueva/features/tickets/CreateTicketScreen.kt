package lopez.villanueva.features.tickets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import lopez.villanueva.R
import lopez.villanueva.components.AppBackButton
import lopez.villanueva.components.AppDropdownField
import lopez.villanueva.components.AppPrimaryButton
import lopez.villanueva.components.AppScreenLayout
import lopez.villanueva.components.AppSkeletonBlock
import lopez.villanueva.components.AppTextField
import lopez.villanueva.components.AppTextInputType
import lopez.villanueva.data.api.ZammadArticleInput
import lopez.villanueva.data.api.ZammadGroup
import lopez.villanueva.data.api.ZammadTicketCreateRequest
import lopez.villanueva.data.api.ZammadTicketPriority
import lopez.villanueva.data.api.ZammadTicketState
import lopez.villanueva.data.api.ZammadUser

@Preview(group = "Screen")
@Composable
fun CreateTicketScreen(
    onBack: () -> Unit = {},
    onSubmit: (ZammadTicketCreateRequest) -> Unit = {},
    currentUser: ZammadUser? = null,
    groups: List<ZammadGroup> = emptyList(),
    priorities: List<ZammadTicketPriority> = emptyList(),
    states: List<ZammadTicketState> = emptyList(),
    isLoadingOptions: Boolean = false,
    isRefreshingOptions: Boolean = false,
    onRefreshOptions: () -> Unit = {},
    isCreating: Boolean = false,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var selectedGroupId by rememberSaveable { mutableStateOf<Long?>(null) }
    var formSubmitted by rememberSaveable { mutableStateOf(false) }

    val customerEmail = currentUser?.email?.takeIf { it.isNotBlank() }
    val selectedGroup = groups.firstOrNull { it.id == selectedGroupId } ?: groups.firstOrNull()
    val selectedPriority = priorities.firstOrNull()
    val selectedState = states.firstOrNull()

    AppScreenLayout(
        title = stringResource(R.string.ticket_create_title),
        navigationIcon = { AppBackButton(onClick = onBack) },
    ) {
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
                if (formSubmitted && customerEmail == null) {
                    Text(
                        text = stringResource(R.string.ticket_customer_email_missing),
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Text(stringResource(R.string.ticket_group_label), color = MaterialTheme.colorScheme.onBackground)
                if (isLoadingOptions && groups.isEmpty() && !isRefreshingOptions) {
                    AppSkeletonBlock(Modifier
                        .fillMaxWidth()
                        .height(56.dp))
                } else {
                    AppDropdownField(
                        value = selectedGroup?.name ?: stringResource(R.string.ticket_group_select),
                        options = groups,
                        optionLabel = ZammadGroup::name,
                        enabled = groups.isNotEmpty() && !isCreating,
                        onOptionSelected = { selectedGroupId = it.id },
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
                        if (
                            title.isNotBlank() &&
                            customerEmail != null &&
                            body.isNotBlank() &&
                            selectedGroup != null
                        ) {
                            onSubmit(
                                ZammadTicketCreateRequest(
                                    title = title.trim(),
                                    group = selectedGroup.name,
                                    customer = customerEmail,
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

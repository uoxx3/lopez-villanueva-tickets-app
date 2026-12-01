package lopez.villanueva.features.tickets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import lopez.villanueva.components.AppBackButton
import lopez.villanueva.components.AppPrimaryButton
import lopez.villanueva.components.AppTextField
import lopez.villanueva.components.AppTextInputType
import lopez.villanueva.components.AppTopBar
import lopez.villanueva.components.AppSegmentedControl

@Composable
fun CreateTicketScreen(onBack: () -> Unit, onCreated: () -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var priority by rememberSaveable { mutableStateOf("Media") }
    var formSubmitted by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        AppTopBar(
            title = "Nuevo ticket",
            navigationIcon = {
                AppBackButton(onClick = onBack)
            },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppTextField(
                value = title,
                onValueChange = { title = it },
                label = "Título",
                leadingIcon = { Text("#") },
                inputType = AppTextInputType.Text,
                required = true,
                showErrors = formSubmitted,
            )
            Text("Prioridad", color = MaterialTheme.colorScheme.onBackground)
            AppSegmentedControl(
                options = listOf("Baja", "Media", "Alta"),
                selectedOption = priority,
                onOptionSelected = { priority = it },
            )
            AppTextField(
                value = description,
                onValueChange = { description = it },
                label = "Describe el problema",
                leadingIcon = { Text("D") },
                inputType = AppTextInputType.Text,
                required = true,
                showErrors = formSubmitted,
                minLines = 5,
                maxLines = 8,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            AppPrimaryButton(
                text = "Crear ticket",
                onClick = {
                    formSubmitted = true
                    if (title.isNotBlank() && description.isNotBlank()) onCreated()
                },
            )
        }
    }
}

package lopez.villanueva.features.tickets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(
            title = "Nuevo ticket",
            navigationIcon = {
                TextButton(onClick = onBack) { Text("< Atrás") }
            },
        )
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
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
            Text("Prioridad")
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

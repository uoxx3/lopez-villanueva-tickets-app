package lopez.villanueva.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import lopez.villanueva.components.AppBackButton
import lopez.villanueva.components.AppPrimaryButton
import lopez.villanueva.components.AppTopBar
import lopez.villanueva.data.api.ApiConfigStore

@Composable
fun ApiConfigurationScreen(
    initialBaseUrl: String,
    showBack: Boolean,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val configStore = remember(context) { ApiConfigStore(context) }
    var baseUrl by rememberSaveable { mutableStateOf(initialBaseUrl) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(
            title = "Servidor de API",
            navigationIcon = {
                if (showBack) AppBackButton(onClick = onBack)
            }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Define el servidor de Zammad. Si falta /api/v1, se agregará automáticamente.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = baseUrl,
                onValueChange = {
                    baseUrl = it
                    errorMessage = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Servidor de Zammad") },
                placeholder = { Text("http://localhost/api/v1") },
                singleLine = true,
                isError = errorMessage != null,
                supportingText = errorMessage?.let { message -> ({ Text(message) }) },
            )
            AppPrimaryButton(
                text = "Guardar y continuar",
                onClick = {
                    try {
                        configStore.saveApiBaseUrl(baseUrl)
                        onSaved()
                    } catch (error: IllegalArgumentException) {
                        errorMessage = error.message ?: "La URL ingresada no es válida."
                    } catch (error: IllegalStateException) {
                        errorMessage = error.message ?: "No se pudo guardar la configuración."
                    }
                },
            )
        }
    }
}

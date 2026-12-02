package lopez.villanueva.features.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import lopez.villanueva.R
import lopez.villanueva.components.AppBackButton
import lopez.villanueva.components.AppPrimaryButton
import lopez.villanueva.components.AppTopBar
import lopez.villanueva.data.api.ApiConfigStore
import lopez.villanueva.data.api.ZammadApi

@Composable
fun ApiConfigurationScreen(
    initialBaseUrl: String,
    showBack: Boolean,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val configStore = remember(context) { ApiConfigStore(context) }
    val coroutineScope = rememberCoroutineScope()
    val invalidUrlMessage = stringResource(R.string.api_configuration_url_invalid)
    val invalidServerMessage = stringResource(R.string.api_configuration_server_invalid)
    val saveErrorMessage = stringResource(R.string.api_configuration_save_failed)
    val checkingMessage = stringResource(R.string.api_configuration_server_checking)
    var baseUrl by rememberSaveable { mutableStateOf(initialBaseUrl) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var isValidating by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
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
                text = if (isValidating) checkingMessage else "Guardar y continuar",
                enabled = !isValidating,
                leadingIcon = if (isValidating) {
                    {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(2.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                } else {
                    null
                },
                onClick = {
                    coroutineScope.launch {
                        isValidating = true
                        errorMessage = null
                        try {
                            val normalizedUrl = ApiConfigStore.validateApiBaseUrl(baseUrl)
                            val isValidServer = ZammadApi(
                                context = context,
                                baseUrl = normalizedUrl,
                            ).validateServerAwait()
                            if (isValidServer) {
                                configStore.saveApiBaseUrl(normalizedUrl)
                                onSaved()
                            } else {
                                errorMessage = invalidServerMessage
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: IllegalArgumentException) {
                            errorMessage = invalidUrlMessage
                        } catch (_: IllegalStateException) {
                            errorMessage = saveErrorMessage
                        } finally {
                            isValidating = false
                        }
                    }
                },
            )
        }
    }
}

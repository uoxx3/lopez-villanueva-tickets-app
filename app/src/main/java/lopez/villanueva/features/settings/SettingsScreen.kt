package lopez.villanueva.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import lopez.villanueva.components.AppTopBar
import lopez.villanueva.components.AppSwitchRow
import lopez.villanueva.components.AppExpandableCard
import lopez.villanueva.components.AppSecondaryButton

@Composable
fun SettingsScreen(onBack: () -> Unit, onLogout: () -> Unit) {
    var notifications by rememberSaveable { mutableStateOf(true) }
    var darkMode by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(
            title = "Configuración",
            navigationIcon = { TextButton(onClick = onBack) { Text("< Atrás") } },
        )
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppSwitchRow("Notificaciones", "Recibir alertas de nuevos cambios", notifications) { notifications = it }
            AppSwitchRow("Tema oscuro", "Usar una apariencia oscura", darkMode) { darkMode = it }

            AppExpandableCard(
                title = "Notificaciones",
                subtitle = "Configura qué alertas deseas recibir",
            ) {
                AppSwitchRow("Tickets", "Cambios en tus solicitudes", true) {}
                AppSwitchRow("Promociones", "Noticias y novedades", false) {}
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                AppSecondaryButton(text = "Cerrar sesión", onClick = onLogout)
            }
        }
    }
}

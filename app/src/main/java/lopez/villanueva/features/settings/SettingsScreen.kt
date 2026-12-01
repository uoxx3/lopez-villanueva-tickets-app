package lopez.villanueva.features.settings

import android.Manifest
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import lopez.villanueva.R
import lopez.villanueva.components.AppBackButton
import lopez.villanueva.components.AppExpandableCard
import lopez.villanueva.components.AppSecondaryButton
import lopez.villanueva.components.AppSnackbar
import lopez.villanueva.components.AppSwitchRow
import lopez.villanueva.components.AppTopBar

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onOpenApiConfiguration: () -> Unit,
    notificationsEnabled: Boolean,
    onNotificationsChanged: (Boolean) -> Boolean,
) {
    val context = LocalContext.current
    val isDeveloperBuild = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    var notifications by rememberSaveable { mutableStateOf(notificationsEnabled) }
    var darkMode by rememberSaveable { mutableStateOf(false) }

    fun enableNotifications() {
        if (onNotificationsChanged(true)) {
            notifications = true
        } else {
            AppSnackbar.show(context, R.string.notifications_saved_credentials_required)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) enableNotifications()
        else AppSnackbar.show(context, R.string.notifications_permission_required)
    }

    fun changeNotifications(enabled: Boolean) {
        if (!enabled) {
            if (onNotificationsChanged(false)) notifications = false
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            enableNotifications()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        AppTopBar(
            title = "Configuración",
            navigationIcon = { AppBackButton(onClick = onBack) },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppSwitchRow(
                title = "Notificaciones",
                subtitle = "Avisos de cambios en tickets (cada 15 min)",
                checked = notifications,
                onCheckedChange = ::changeNotifications,
            )
            AppSwitchRow(
                "Tema oscuro",
                "Usar una apariencia oscura",
                darkMode,
            ) { darkMode = it }
            if (isDeveloperBuild) {
                AppSecondaryButton(
                    text = "Configurar servidor de API",
                    onClick = onOpenApiConfiguration,
                )
            }

            AppExpandableCard(
                title = "Notificaciones",
                subtitle = "Configura qué alertas deseas recibir",
            ) {
                AppSwitchRow("Tickets", "Cambios en tus solicitudes", notifications) {
                    changeNotifications(it)
                }
                AppSwitchRow("Promociones", "Noticias y novedades", false) {}
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                AppSecondaryButton(text = "Cerrar sesión", onClick = onLogout)
            }
        }
    }
}

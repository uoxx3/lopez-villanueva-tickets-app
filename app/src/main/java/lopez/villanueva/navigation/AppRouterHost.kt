package lopez.villanueva.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import lopez.villanueva.data.api.ApiConfigStore
import lopez.villanueva.data.api.ZammadTicket
import lopez.villanueva.data.api.ZammadUser
import lopez.villanueva.extensions.orElse
import lopez.villanueva.features.auth.LoginScreen
import lopez.villanueva.features.dashboard.DashboardScreen
import lopez.villanueva.features.profile.ProfileScreen
import lopez.villanueva.features.settings.ApiConfigurationScreen
import lopez.villanueva.features.settings.SettingsScreen
import lopez.villanueva.features.tickets.CreateTicketScreen
import lopez.villanueva.features.tickets.TicketsScreen

private val bottomDestinations = listOf(
    AppRoute.Dashboard,
    AppRoute.Tickets,
    AppRoute.Profile,
)

@Composable
fun AppRouterHost(
    router: AppRouter,
    onLogin: (String, String, Boolean) -> Unit,
    isLoginLoading: Boolean,
    currentUser: ZammadUser?,
    tickets: List<ZammadTicket>,
    isDashboardLoading: Boolean,
    areTicketsLoading: Boolean,
    notificationsEnabled: Boolean,
    onNotificationsChanged: (Boolean) -> Boolean,
    onLogout: () -> Unit,
) {
    when (val route = router.currentRoute) {
        AppRoute.Login -> LoginScreen(
            onLogin = onLogin,
            isLoading = isLoginLoading,
        )

        AppRoute.Dashboard -> AppShell(router = router, route = route) {
            DashboardScreen(
                onCreateTicket = { router.navigate(AppRoute.CreateTicket) },
                tickets = tickets,
                currentUser = currentUser,
                isLoading = isDashboardLoading,
            )
        }

        AppRoute.Tickets -> AppShell(router = router, route = route) {
            TicketsScreen(
                onCreateTicket = { router.navigate(AppRoute.CreateTicket) },
                tickets = tickets,
                isLoading = areTicketsLoading,
            )
        }

        AppRoute.Profile -> AppShell(router = router, route = route) {
            ProfileScreen(onOpenSettings = { router.navigate(AppRoute.Settings) })
        }

        AppRoute.Settings -> SettingsScreen(
            onBack = { router.popBackStack() },
            onLogout = onLogout,
            onNotificationsChanged = onNotificationsChanged,
            notificationsEnabled = notificationsEnabled,
            onOpenApiConfiguration = {
                router.navigate(AppRoute.ApiConfiguration(returnRoute = AppRoute.Settings))
            },
        )

        is AppRoute.ApiConfiguration -> ApiConfigurationScreen(
            initialBaseUrl = ApiConfigStore(LocalContext.current)
                .getApiBaseUrl()
                .orElse("http://localhost/api/v1"),
            showBack = route.returnRoute != AppRoute.Login,
            onBack = { router.popBackStack() },
            onSaved = { router.replace(route.returnRoute) },
        )

        AppRoute.CreateTicket -> CreateTicketScreen(
            onBack = { router.popBackStack() },
            onCreated = { router.popBackStack() },
        )
    }
}

@Composable
private fun AppShell(
    router: AppRouter,
    route: AppRoute,
    content: @Composable () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                modifier = Modifier.clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
            ) {
                bottomDestinations.forEach { destination ->
                    val (label, icon) = when (destination) {
                        AppRoute.Dashboard -> "Inicio" to Icons.Filled.Home
                        AppRoute.Tickets -> "Tickets" to Icons.Filled.ConfirmationNumber
                        AppRoute.Profile -> "Perfil" to Icons.Filled.Person
                        else -> "" to Icons.Filled.Home
                    }
                    NavigationBarItem(
                        selected = route == destination,
                        onClick = { router.navigateToTopLevel(destination) },
                        icon = { Icon(imageVector = icon, contentDescription = label) },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        androidx.compose.foundation.layout.Box(modifier = Modifier.padding(innerPadding)) {
            content()
        }
    }
}

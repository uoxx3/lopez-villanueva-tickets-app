package lopez.villanueva.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import lopez.villanueva.features.auth.LoginScreen
import lopez.villanueva.features.dashboard.DashboardScreen
import lopez.villanueva.features.profile.ProfileScreen
import lopez.villanueva.features.settings.SettingsScreen
import lopez.villanueva.features.tickets.CreateTicketScreen
import lopez.villanueva.features.tickets.TicketsScreen

private val bottomDestinations = listOf(
    AppRoute.Dashboard,
    AppRoute.Tickets,
    AppRoute.Profile,
)

@Composable
fun AppRouterHost(router: AppRouter) {
    when (val route = router.currentRoute) {
        AppRoute.Login -> LoginScreen(
            onLogin = { router.replace(AppRoute.Dashboard) },
        )

        AppRoute.Dashboard -> AppShell(router = router, route = route) {
            DashboardScreen(onCreateTicket = { router.navigate(AppRoute.CreateTicket) })
        }

        AppRoute.Tickets -> AppShell(router = router, route = route) {
            TicketsScreen(onCreateTicket = { router.navigate(AppRoute.CreateTicket) })
        }

        AppRoute.Profile -> AppShell(router = router, route = route) {
            ProfileScreen(onOpenSettings = { router.navigate(AppRoute.Settings) })
        }

        AppRoute.Settings -> SettingsScreen(
            onBack = { router.popBackStack() },
            onLogout = { router.replace(AppRoute.Login) },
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
                        icon = {
                            Icon(imageVector = icon, contentDescription = label)
                        },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.padding(innerPadding),
        ) {
            content()
        }
    }
}

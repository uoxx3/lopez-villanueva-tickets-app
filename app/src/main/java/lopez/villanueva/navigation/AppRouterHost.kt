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
import lopez.villanueva.data.api.ZammadGroup
import lopez.villanueva.data.api.ZammadTicket
import lopez.villanueva.data.api.ZammadTicketArticle
import lopez.villanueva.data.api.ZammadTicketCreateRequest
import lopez.villanueva.data.api.ZammadTicketPriority
import lopez.villanueva.data.api.ZammadTicketState
import lopez.villanueva.data.api.ZammadUser
import lopez.villanueva.extensions.orElse
import lopez.villanueva.features.auth.LoginScreen
import lopez.villanueva.features.dashboard.DashboardScreen
import lopez.villanueva.features.profile.ProfileScreen
import lopez.villanueva.features.settings.ApiConfigurationScreen
import lopez.villanueva.features.settings.SettingsScreen
import lopez.villanueva.features.tickets.CreateTicketScreen
import lopez.villanueva.features.tickets.TicketDetailScreen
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
    ticketCustomerNames: Map<Long, String>,
    selectedTicket: ZammadTicket?,
    ticketArticles: List<ZammadTicketArticle>,
    isTicketDetailLoading: Boolean,
    isUpdatingTicket: Boolean,
    isSendingTicketReply: Boolean,
    onUpdateTicketState: (Long, String) -> Unit,
    onSendTicketReply: (Long, String, () -> Unit) -> Unit,
    groups: List<ZammadGroup>,
    priorities: List<ZammadTicketPriority>,
    states: List<ZammadTicketState>,
    dashboardStateIds: Set<Long>?,
    onDashboardStateIdsChanged: (Set<Long>) -> Unit,
    isDashboardLoading: Boolean,
    isDashboardRefreshing: Boolean,
    onRefreshDashboard: () -> Unit,
    areTicketsLoading: Boolean,
    isCreateOptionsLoading: Boolean,
    isCreateOptionsRefreshing: Boolean,
    onRefreshCreateOptions: () -> Unit,
    isCreatingTicket: Boolean,
    onSubmitTicket: (ZammadTicketCreateRequest) -> Unit,
    notificationsEnabled: Boolean,
    onNotificationsChanged: (Boolean) -> Boolean,
    onLogout: () -> Unit,
) {
    val stateNames = states.associate { it.id to it.name }
    val priorityNames = priorities.associate { it.id to it.name }
    when (val route = router.currentRoute) {
        AppRoute.Login -> LoginScreen(
            onLogin = onLogin,
            isLoading = isLoginLoading,
        )

        AppRoute.Dashboard -> AppShell(router = router, route = route) {
            DashboardScreen(
                onTicketClick = { router.navigate(AppRoute.TicketDetail(it)) },
                tickets = tickets,
                currentUser = currentUser,
                stateNames = stateNames,
                priorityNames = priorityNames,
                visibleStateIds = dashboardStateIds,
                isLoading = isDashboardLoading,
                isRefreshing = isDashboardRefreshing,
                onRefresh = onRefreshDashboard,
            )
        }

        AppRoute.Tickets -> AppShell(router = router, route = route) {
            TicketsScreen(
                onCreateTicket = { router.navigate(AppRoute.CreateTicket) },
                tickets = tickets,
                currentUserId = currentUser?.id,
                isAssignableAgent = currentUser?.groupIds?.values?.any { it.isNotEmpty() } == true,
                ticketCustomerNames = ticketCustomerNames,
                stateNames = stateNames,
                priorityNames = priorityNames,
                isLoading = areTicketsLoading,
                onTicketClick = { router.navigate(AppRoute.TicketDetail(it)) },
            )
        }

        AppRoute.Profile -> AppShell(router = router, route = route) {
            ProfileScreen(
                currentUser = currentUser,
                onOpenSettings = { router.navigate(AppRoute.Settings) },
            )
        }

        AppRoute.Settings -> SettingsScreen(
            onBack = { router.popBackStack() },
            onLogout = onLogout,
            onNotificationsChanged = onNotificationsChanged,
            notificationsEnabled = notificationsEnabled,
            states = states,
            dashboardStateIds = dashboardStateIds,
            onDashboardStateIdsChanged = onDashboardStateIdsChanged,
            onOpenApiConfiguration = {
                router.navigate(AppRoute.ApiConfiguration(returnRoute = AppRoute.Settings))
            },
        )

        is AppRoute.ApiConfiguration -> ApiConfigurationScreen(
            initialBaseUrl = ApiConfigStore(LocalContext.current)
                .getApiBaseUrl()
                .orElse("http://10.5.50.45:8080/api/v1"),
            showBack = route.returnRoute != AppRoute.Login,
            onBack = { router.popBackStack() },
            onSaved = { router.replace(route.returnRoute) },
        )

        AppRoute.CreateTicket -> CreateTicketScreen(
            onBack = { router.popBackStack() },
            onSubmit = onSubmitTicket,
            currentUser = currentUser,
            groups = groups,
            priorities = priorities,
            states = states,
            isLoadingOptions = isCreateOptionsLoading,
            isRefreshingOptions = isCreateOptionsRefreshing,
            onRefreshOptions = onRefreshCreateOptions,
            isCreating = isCreatingTicket,
        )

        is AppRoute.TicketDetail -> TicketDetailScreen(
            onBack = { router.popBackStack() },
            ticket = selectedTicket?.takeIf { it.id == route.ticketId }
                ?: tickets.firstOrNull { it.id == route.ticketId },
            articles = ticketArticles,
            currentUser = currentUser,
            states = states,
            stateNames = stateNames,
            priorityNames = priorityNames,
            isLoading = isTicketDetailLoading,
            isUpdatingTicket = isUpdatingTicket,
            isSendingReply = isSendingTicketReply,
            onUpdateState = onUpdateTicketState,
            onSendReply = onSendTicketReply,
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

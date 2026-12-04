package lopez.villanueva

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import lopez.villanueva.components.AppSnackbarHost
import lopez.villanueva.data.api.ApiConfigStore
import lopez.villanueva.navigation.AppRoute
import lopez.villanueva.navigation.AppRouter
import lopez.villanueva.navigation.AppRouterHost
import lopez.villanueva.presentation.AppViewModel
import lopez.villanueva.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(dynamicColor = false) {
                App()
            }
        }
    }
}

@Composable
private fun StartupSplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "T",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = stringResource(R.string.startup_loading),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.bodyLarge,
            )
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun App() {
    AppSnackbarHost { AppContent() }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current.applicationContext
    val viewModel: AppViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()
    val apiConfigStore = remember(context) { ApiConfigStore(context) }
    val initialRoute = remember(apiConfigStore) {
        apiConfigStore.getApiBaseUrl()?.let { AppRoute.Login }
            ?: AppRoute.ApiConfiguration(returnRoute = AppRoute.Login)
    }
    val router = remember(initialRoute) { AppRouter(initialRoute = initialRoute) }

    val shouldRedirectToDashboard = !uiState.isInitializing &&
            uiState.currentUser != null &&
            (router.currentRoute == AppRoute.Login || router.currentRoute == initialRoute)
    LaunchedEffect(uiState.currentUser, uiState.isInitializing, router.currentRoute) {
        if (shouldRedirectToDashboard) router.replace(AppRoute.Dashboard)
    }

    if (uiState.isInitializing || shouldRedirectToDashboard) {
        StartupSplashScreen()
        return
    }

    LaunchedEffect(router.currentRoute) {
        when (val route = router.currentRoute) {
            AppRoute.CreateTicket -> viewModel.loadCreateOptions()
            is AppRoute.TicketDetail -> viewModel.loadTicketDetail(route.ticketId)
            else -> Unit
        }
    }

    BackHandler(enabled = router.canPop) {
        router.popBackStack()
    }

    AppRouterHost(
        router = router,
        onLogin = viewModel::login,
        isLoginLoading = uiState.isAuthenticating,
        currentUser = uiState.currentUser,
        tickets = uiState.tickets,
        ticketCustomerNames = uiState.ticketCustomerNames,
        selectedTicket = uiState.selectedTicket,
        ticketArticles = uiState.ticketArticles,
        isTicketDetailLoading = uiState.isTicketDetailLoading,
        isUpdatingTicket = uiState.isUpdatingTicket,
        isSendingTicketReply = uiState.isSendingTicketReply,
        onUpdateTicketState = viewModel::updateTicketState,
        onSendTicketReply = { ticketId, body, onSent ->
            viewModel.sendTicketReply(ticketId, body, onSent)
        },
        groups = uiState.groups,
        priorities = uiState.priorities,
        states = uiState.states,
        dashboardStateIds = uiState.dashboardStateIds,
        onDashboardStateIdsChanged = viewModel::setDashboardStateIds,
        isDashboardLoading = uiState.isTicketsLoading,
        isDashboardRefreshing = uiState.isTicketsRefreshing,
        onRefreshDashboard = viewModel::refreshTickets,
        areTicketsLoading = uiState.isTicketsLoading,
        isCreateOptionsLoading = uiState.isCreateOptionsLoading,
        isCreateOptionsRefreshing = uiState.isCreateOptionsRefreshing,
        onRefreshCreateOptions = viewModel::refreshCreateOptions,
        isCreatingTicket = uiState.isCreatingTicket,
        onSubmitTicket = { request ->
            viewModel.createTicket(request) { router.popBackStack() }
        },
        notificationsEnabled = uiState.notificationsEnabled,
        onNotificationsChanged = viewModel::setNotificationsEnabled,
        onLogout = {
            viewModel.logout { router.replace(AppRoute.Login) }
        },
    )
}

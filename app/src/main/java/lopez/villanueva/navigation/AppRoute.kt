package lopez.villanueva.navigation

sealed interface AppRoute {
    data object Login : AppRoute
    data object Dashboard : AppRoute
    data object Tickets : AppRoute
    data object Profile : AppRoute
    data object Settings : AppRoute
    data class ApiConfiguration(val returnRoute: AppRoute) : AppRoute
    data object CreateTicket : AppRoute
    data class TicketDetail(val ticketId: Long) : AppRoute
}

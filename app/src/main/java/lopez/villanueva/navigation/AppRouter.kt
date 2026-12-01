package lopez.villanueva.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class AppRouter(initialRoute: AppRoute) {
    private val backStack = mutableStateListOf(initialRoute)

    var currentRoute by mutableStateOf<AppRoute>(initialRoute)
        private set

    val canPop: Boolean
        get() = backStack.size > 1

    fun navigate(route: AppRoute) {
        if (currentRoute != route) {
            backStack += route
            currentRoute = route
        }
    }

    fun navigateToTopLevel(route: AppRoute) {
        backStack.clear()
        backStack += route
        currentRoute = route
    }

    fun replace(route: AppRoute) {
        backStack.clear()
        backStack += route
        currentRoute = route
    }

    fun popBackStack(): Boolean {
        if (!canPop) return false
        backStack.removeAt(backStack.lastIndex)
        currentRoute = backStack.last()
        return true
    }
}

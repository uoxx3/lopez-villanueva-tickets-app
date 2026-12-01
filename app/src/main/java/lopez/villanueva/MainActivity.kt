package lopez.villanueva

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import lopez.villanueva.navigation.AppRoute
import lopez.villanueva.navigation.AppRouter
import lopez.villanueva.navigation.AppRouterHost
import lopez.villanueva.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(dynamicColor = true) {
                App()
            }
        }
    }
}

@Composable
fun App() {
    val router = remember { AppRouter(initialRoute = AppRoute.Login) }

    BackHandler(enabled = router.canPop) {
        router.popBackStack()
    }

    AppRouterHost(router = router)
}

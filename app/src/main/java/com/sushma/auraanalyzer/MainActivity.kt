package com.sushma.auraanalyzer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.sushma.auraanalyzer.data.model.ScanType
import com.sushma.auraanalyzer.ui.history.HistoryScreen
import com.sushma.auraanalyzer.ui.home.HomeScreen
import com.sushma.auraanalyzer.ui.result.ResultScreen
import com.sushma.auraanalyzer.ui.scan.camera.CameraScanScreen
import com.sushma.auraanalyzer.ui.scan.nearby.NearbyScanScreen
import com.sushma.auraanalyzer.ui.scan.touch.TouchScanScreen
import com.sushma.auraanalyzer.ui.theme.AuraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AuraTheme { AppNavHost() }
        }
    }
}

private object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val RESULT = "result/{id}"
    fun scan(type: ScanType) = "scan/${type.name}"
    fun result(id: String) = "result/$id"
}

@Composable
private fun AppNavHost(nav: NavHostController = rememberNavController()) {
    val finished: (String) -> Unit = { id ->
        nav.navigate(Routes.result(id)) { popUpTo(Routes.HOME) }
    }
    NavHost(
        navController = nav,
        startDestination = Routes.HOME,
        enterTransition = { slideInHorizontally(tween(380)) { it / 4 } + fadeIn(tween(380)) },
        exitTransition = { fadeOut(tween(250)) },
        popEnterTransition = { fadeIn(tween(300)) },
        popExitTransition = { slideOutHorizontally(tween(320)) { it / 4 } + fadeOut(tween(320)) },
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onScan = { nav.navigate(Routes.scan(it)) },
                onOpen = { nav.navigate(Routes.result(it)) },
                onHistory = { nav.navigate(Routes.HISTORY) },
            )
        }
        composable(Routes.scan(ScanType.TOUCH)) { TouchScanScreen(onBack = { nav.popBackStack() }, onFinished = finished) }
        composable(Routes.scan(ScanType.CAMERA)) { CameraScanScreen(onBack = { nav.popBackStack() }, onFinished = finished) }
        composable(Routes.scan(ScanType.NEARBY)) { NearbyScanScreen(onBack = { nav.popBackStack() }, onFinished = finished) }
        composable(Routes.RESULT) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            ResultScreen(
                id = id,
                onBack = { nav.popBackStack() },
                onScanAgain = { nav.popBackStack(Routes.HOME, inclusive = false) },
                onHistory = { nav.navigate(Routes.HISTORY) },
            )
        }
        composable(Routes.HISTORY) {
            HistoryScreen(onBack = { nav.popBackStack() }, onOpen = { nav.navigate(Routes.result(it)) })
        }
    }
}

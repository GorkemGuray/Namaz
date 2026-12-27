package co.gorkem.namaz.wear

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import co.gorkem.namaz.wear.ui.WearViewModel
import co.gorkem.namaz.wear.ui.screens.WearHomeScreen
import co.gorkem.namaz.wear.ui.screens.WearQadaScreen
import co.gorkem.namaz.wear.ui.screens.WearQiblaScreen
import co.gorkem.namaz.wear.ui.screens.WearZikirmatikScreen
import co.gorkem.namaz.wear.ui.theme.WearTheme

@Composable
fun WearApp(
    viewModel: WearViewModel = hiltViewModel()
) {
    val themeId by viewModel.themeId.collectAsState()
    val navController = androidx.wear.compose.navigation.rememberSwipeDismissableNavController()
    val context = LocalContext.current
    val initialRoute = remember {
        (context as? android.app.Activity)?.intent?.getStringExtra("open_route")?.takeIf { it in setOf("home", "qibla", "zikirmatik", "qada") } ?: "home"
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    WearTheme(themeId = themeId) {
        AppScaffold {
            SwipeDismissableNavHost(
                navController = navController,
                startDestination = initialRoute
            ) {
                composable("home") {
                    WearHomeScreen(
                        viewModel = viewModel,
                        onNavigateToQibla = {
                            navController.navigate("qibla")
                        },
                        onNavigateToZikirmatik = {
                            navController.navigate("zikirmatik")
                        },
                        onNavigateToQada = {
                            navController.navigate("qada")
                        }
                    )
                }
                composable("qibla") {
                    WearQiblaScreen(
                        onNavigateBack = {
                            navController.popBackStack()
                        }
                    )
                }
                composable("zikirmatik") {
                    WearZikirmatikScreen()
                }
                composable("qada") {
                    WearQadaScreen()
                }
            }
        }
    }
}

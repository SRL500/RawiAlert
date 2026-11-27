package com.rawialert.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rawialert.ui.screens.*
import com.rawialert.ui.theme.Navy900
import com.rawialert.ui.theme.RailAmber
import com.rawialert.ui.theme.RawiAlertTheme
import com.rawialert.ui.theme.TextMuted
import com.rawialert.ui.viewmodel.RailwayViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Boarding : Screen("boarding", "Boarding", Icons.Default.DirectionsTransit)
    object Guardian : Screen("guardian", "Guardian", Icons.Default.Security)
    object Disruptions : Screen("disruptions", "Disruptions", Icons.Default.Warning)
    object Community : Screen("community", "Reports", Icons.Default.Group)
    object Simulation : Screen("simulation", "Sim", Icons.Default.Science)
}

class MainActivity : ComponentActivity() {

    private val viewModel: RailwayViewModel by viewModels()

    // =========================================================================
    // RUNTIME PERMISSION HANDLING
    // Android 6.0+ requires explicit runtime permission requests for dangerous
    // permissions. Without this, the app silently fails to receive GPS updates.
    // =========================================================================

    /**
     * Step 1: Request foreground location (ACCESS_FINE_LOCATION + ACCESS_COARSE_LOCATION).
     * On grant, proceed to request background location (Android 10+) and notifications (Android 13+).
     */
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (fineGranted || coarseGranted) {
            // Foreground location granted — now request background location if needed
            requestBackgroundLocationIfNeeded()
        }
        // If denied, app will show GPS-unavailable state in Journey Guardian.
        // We do not force-close or loop — user can grant via Settings later.
    }

    /**
     * Step 2: Request background location (ACCESS_BACKGROUND_LOCATION).
     * Android 10+ requires this as a separate request AFTER foreground location is granted.
     * This enables the foreground service to receive GPS updates when screen is off.
     */
    private val backgroundLocationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        // Whether granted or not, proceed to notification permission
        requestNotificationPermissionIfNeeded()
    }

    /**
     * Step 3: Request notification permission (POST_NOTIFICATIONS).
     * Android 13+ (API 33) requires explicit permission for showing notifications.
     * Without this, the foreground service notification is suppressed.
     */
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission flow complete. App will function with whatever permissions were granted.
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request permissions on first launch (or if not yet granted)
        requestLocationPermissions()

        setContent {
            RawiAlertTheme {
                MainAppScaffold(viewModel)
            }
        }
    }

    private fun requestLocationPermissions() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted) {
            // Request foreground location permissions first
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            // Already have foreground location, check background + notifications
            requestBackgroundLocationIfNeeded()
        }
    }

    private fun requestBackgroundLocationIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val bgGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (!bgGranted) {
                backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                return
            }
        }
        // Background location already granted or not needed — check notifications
        requestNotificationPermissionIfNeeded()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!notifGranted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
fun MainAppScaffold(viewModel: RailwayViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val navigationItems = listOf(
        Screen.Home,
        Screen.Boarding,
        Screen.Guardian,
        Screen.Disruptions,
        Screen.Community,
        Screen.Simulation
    )

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Navy900
            ) {
                navigationItems.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = currentRoute == screen.route,
                        onClick = {
                            if (currentRoute != screen.route) {
                                navController.navigate(screen.route) {
                                    popUpTo(Screen.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Navy900,
                            selectedTextColor = RailAmber,
                            indicatorColor = RailAmber,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    onNavigateToBoarding = { navController.navigate(Screen.Boarding.route) },
                    onNavigateToJourney = { navController.navigate(Screen.Guardian.route) },
                    onNavigateToDisruptions = { navController.navigate(Screen.Disruptions.route) }
                )
            }
            composable(Screen.Boarding.route) {
                SmartBoardingScreen(viewModel)
            }
            composable(Screen.Guardian.route) {
                JourneyGuardianScreen(viewModel)
            }
            composable(Screen.Disruptions.route) {
                DisruptionsScreen(viewModel)
            }
            composable(Screen.Community.route) {
                CommunityReportScreen(viewModel)
            }
            composable(Screen.Simulation.route) {
                SimulationScreen(viewModel)
            }
        }
    }
}

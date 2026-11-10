package com.rawialert.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RawiAlertTheme {
                MainAppScaffold(viewModel)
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

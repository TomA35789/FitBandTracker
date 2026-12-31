package com.fitbandtracker.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fitbandtracker.app.ui.dashboard.DashboardScreen
import com.fitbandtracker.app.ui.hydration.HydrationScreen
import com.fitbandtracker.app.ui.nutrition.BarcodeScannerScreen
import com.fitbandtracker.app.ui.nutrition.NutritionScreen
import com.fitbandtracker.app.ui.settings.SettingsScreen
import com.fitbandtracker.app.ui.workouts.WorkoutsScreen

@Composable
fun FitBandNavHost(
    openScannerOnStart: Boolean = false,
    onScannerIntentConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var pendingScannedBarcode by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(openScannerOnStart) {
        if (openScannerOnStart) {
            navController.navigate(Screen.Scanner.route)
            onScannerIntentConsumed()
        }
    }

    val showBottomBar = currentRoute in Screen.bottomNavItems.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    Screen.bottomNavItems.forEach { screen ->
                        val selected = currentRoute == screen.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                screen.icon?.let { Icon(it, contentDescription = screen.label) }
                            },
                            label = { Text(screen.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    onOpenScanner = { navController.navigate(Screen.Scanner.route) },
                    onOpenSettings = { navController.navigate(Screen.Settings.route) }
                )
            }
            composable(Screen.Nutrition.route) {
                NutritionScreen(
                    scannedBarcode = pendingScannedBarcode,
                    onBarcodeConsumed = { pendingScannedBarcode = null },
                    onOpenScanner = { navController.navigate(Screen.Scanner.route) }
                )
            }
            composable(Screen.Workouts.route) {
                WorkoutsScreen()
            }
            composable(Screen.Hydration.route) {
                HydrationScreen()
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Scanner.route) {
                BarcodeScannerScreen(
                    onBarcodeDetected = { code ->
                        pendingScannedBarcode = code
                        navController.navigate(Screen.Nutrition.route) {
                            popUpTo(Screen.Scanner.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onClose = { navController.popBackStack() }
                )
            }
        }
    }
}

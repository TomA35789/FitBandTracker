package com.fitbandtracker.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val label: String, val icon: ImageVector? = null) {
    data object Dashboard : Screen("dashboard", "Accueil", Icons.Rounded.Dashboard)
    data object Nutrition : Screen("nutrition", "Repas", Icons.Rounded.Restaurant)
    data object Workouts : Screen("workouts", "Sport", Icons.Rounded.FitnessCenter)
    data object Hydration : Screen("hydration", "Eau", Icons.Rounded.WaterDrop)
    data object Settings : Screen("settings", "Réglages", Icons.Rounded.Settings)
    data object Scanner : Screen("scanner", "Scanner", null)

    companion object {
        val bottomNavItems = listOf(Dashboard, Nutrition, Workouts, Hydration, Settings)
    }
}

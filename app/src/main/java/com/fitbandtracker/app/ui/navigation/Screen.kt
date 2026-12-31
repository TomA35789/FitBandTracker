package com.fitbandtracker.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val label: String, val icon: ImageVector? = null) {
    data object Dashboard : Screen("dashboard", "Accueil", Icons.Rounded.Home)
    data object Nutrition : Screen("nutrition", "Nutrition", Icons.Rounded.Restaurant)
    data object Workouts : Screen("workouts", "Sport", Icons.Rounded.FitnessCenter)
    data object Hydration : Screen("hydration", "Hydratation", Icons.Rounded.WaterDrop)
    data object Settings : Screen("settings", "Réglages", null)
    data object Scanner : Screen("scanner", "Scanner", null)

    companion object {
        // Strict 4-tab minimalist bottom bar (Settings is accessed from top-right gear on Home)
        val bottomNavItems = listOf(Dashboard, Nutrition, Workouts, Hydration)
    }
}

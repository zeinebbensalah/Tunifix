package com.tunifix.app.presentation.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState

sealed class Screen(val route: String, val icon: ImageVector, val label: String) {
    object Map : Screen("map", Icons.Filled.Map, "Map")
    object Report : Screen("report", Icons.Filled.Camera, "Report")
    object Profile : Screen("profile", Icons.Filled.Person, "Profile")
    object Dashboard : Screen("dashboard", Icons.Filled.Dashboard, "Dashboard")
    object Login : Screen("login", Icons.Filled.Lock, "Login")
    object Register : Screen("register", Icons.Filled.PersonAdd, "Register")
    object Leaderboard : Screen("leaderboard", Icons.Filled.Star, "Leaderboard")
}

@Composable
fun TunifixNavBar(navController: NavController, userRole: String) {
    val screens = buildList {
        add(Screen.Map)
        add(Screen.Report)
        add(Screen.Profile)
        if (userRole in listOf("AUTHORITY", "ADMIN")) add(Screen.Dashboard)
    }
    NavigationBar {
        val entry by navController.currentBackStackEntryAsState()
        screens.forEach { screen ->
            NavigationBarItem(
                selected = entry?.destination?.route == screen.route,
                onClick = { navController.navigate(screen.route) {
                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }},
                icon = { Icon(screen.icon, screen.label) },
                label = { Text(screen.label) }
            )
        }
    }
}
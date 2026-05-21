package com.tunifix.app

// ── FIXED ──────────────────────────────────────────────────────────────────────
// 1. Profile route now calls ProfileScreen (not the old LeaderboardScreen).
// 2. ProfileScreen receives an onLogout callback that navigates back to Login
//    and clears the back stack — prevents users getting stuck after signing out.
// 3. isLoggedIn is now a remembered MutableState so the bottom bar and start
//    destination react correctly after logout without needing to restart the app.
// ──────────────────────────────────────────────────────────────────────────────

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.tunifix.app.presentation.auth.LoginScreen
import com.tunifix.app.presentation.auth.RegisterScreen
import com.tunifix.app.presentation.common.Screen
import com.tunifix.app.presentation.common.TunifixNavBar
import com.tunifix.app.presentation.common.TunifixTheme
import com.tunifix.app.presentation.dashboard.DashboardScreen
import com.tunifix.app.presentation.map.MapScreen
import com.tunifix.app.presentation.profile.ProfileScreen   // FIXED: was LeaderboardScreen
import com.tunifix.app.presentation.report.ReportScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TunifixTheme {
                TunifixRootApp()
            }
        }
    }
}

@Composable
fun TunifixRootApp() {
    val navController = rememberNavController()

    // FIXED: use mutableState so recomposition happens on login/logout
    var isLoggedIn by remember { mutableStateOf(Firebase.auth.currentUser != null) }
    var userRole   by remember { mutableStateOf("CITIZEN") }

    val startDestination = if (isLoggedIn) Screen.Map.route else Screen.Login.route

    // Track current route to hide nav bar on auth screens
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val authRoutes = setOf(Screen.Login.route, Screen.Register.route)

    Scaffold(
        bottomBar = {
            if (isLoggedIn && currentRoute !in authRoutes) {
                TunifixNavBar(navController = navController, userRole = userRole)
            }
        }
    ) { innerPadding ->

        NavHost(
            navController    = navController,
            startDestination = startDestination,
            modifier         = Modifier.padding(innerPadding)
        ) {

            composable(Screen.Login.route) {
                LoginScreen(
                    onSuccess = {
                        isLoggedIn = true
                        navController.navigate(Screen.Map.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    },
                    onNavigateToRegister = {
                        navController.navigate(Screen.Register.route)
                    }
                )
            }

            composable(Screen.Register.route) {
                RegisterScreen(
                    onSuccess = {
                        isLoggedIn = true
                        navController.navigate(Screen.Map.route) {
                            popUpTo(Screen.Register.route) { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        navController.popBackStack()
                    }
                )
            }

            composable(Screen.Map.route) {
                MapScreen()
            }

            composable(Screen.Report.route) {
                ReportScreen(
                    onSuccess = {
                        navController.navigate(Screen.Map.route)
                    }
                )
            }

            // FIXED: was LeaderboardScreen() — now ProfileScreen() with logout handling
            composable(Screen.Profile.route) {
                ProfileScreen(
                    onLogout = {
                        isLoggedIn = false
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Dashboard.route) {
                DashboardScreen()
            }
        }
    }
}
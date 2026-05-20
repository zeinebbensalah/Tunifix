package com.tunifix.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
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
import com.tunifix.app.presentation.profile.LeaderboardScreen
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

    val isLoggedIn = Firebase.auth.currentUser != null

    val startDestination =
        if (isLoggedIn) Screen.Map.route else Screen.Login.route

    var userRole by remember { mutableStateOf("CITIZEN") }

    Scaffold(
        bottomBar = {
            if (isLoggedIn) {
                TunifixNavBar(
                    navController = navController,
                    userRole = userRole
                )
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {

            composable(Screen.Login.route) {
                LoginScreen(
                    onSuccess = {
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

            composable(Screen.Profile.route) {
                LeaderboardScreen()
            }

            composable(Screen.Dashboard.route) {
                DashboardScreen()
            }
        }
    }
}
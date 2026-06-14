package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Create
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.ui.*
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val isDarkTheme = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            
            MyApplicationTheme(darkTheme = isDarkTheme) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                // Identify if bottom navigation bar is active on the current screen
                val showBottomNav = currentRoute in listOf("dashboard", "library", "workspace")

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (showBottomNav) {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = currentRoute == "dashboard",
                                    onClick = {
                                        navController.navigate("dashboard") {
                                            popUpTo("dashboard") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(Icons.Filled.Analytics, contentDescription = "Dashboard") },
                                    label = { Text("Dashboard", style = MaterialTheme.typography.labelSmall) }
                                )

                                NavigationBarItem(
                                    selected = currentRoute == "library",
                                    onClick = {
                                        navController.navigate("library") {
                                            popUpTo("dashboard")
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(Icons.Filled.Book, contentDescription = "PYQ Library") },
                                    label = { Text("3000+ PYQs", style = MaterialTheme.typography.labelSmall) }
                                )

                                NavigationBarItem(
                                    selected = currentRoute == "workspace",
                                    onClick = {
                                        navController.navigate("workspace") {
                                            popUpTo("dashboard")
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(Icons.Filled.Create, contentDescription = "Drafter") },
                                    label = { Text("Workspace", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "dashboard",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("dashboard") {
                            DashboardScreen(
                                viewModel = viewModel,
                                onNavigateToLibrary = { navController.navigate("library") },
                                onNavigateToWorkspace = { navController.navigate("workspace") },
                                onNavigateToReport = { id -> navController.navigate("report/$id") }
                            )
                        }

                        composable("library") {
                            LibraryScreen(
                                viewModel = viewModel,
                                onNavigateToWorkspace = { navController.navigate("workspace") }
                            )
                        }

                        composable("workspace") {
                            WorkspaceScreen(
                                viewModel = viewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onEvaluationCompleted = { id ->
                                    navController.navigate("report/$id") {
                                        // Clear workspace screen from the backstack so pressing back from Report goes to Dashboard
                                        popUpTo("workspace") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(
                            route = "report/{id}",
                            arguments = listOf(navArgument("id") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val id = backStackEntry.arguments?.getInt("id") ?: -1
                            ReportScreen(
                                viewModel = viewModel,
                                evaluationId = id,
                                onNavigateBack = { navController.navigate("dashboard") },
                                onNavigateToChat = { navController.navigate("chat") }
                            )
                        }

                        composable("chat") {
                            ChatScreen(
                                viewModel = viewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}

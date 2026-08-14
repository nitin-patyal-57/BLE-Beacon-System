package com.example.beaconfinder.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.beaconfinder.repository.BeaconRepository
import com.example.beaconfinder.repository.SettingsRepository
import com.example.beaconfinder.ui.debug.DebugScreen
import com.example.beaconfinder.ui.details.DetailsScreen
import com.example.beaconfinder.ui.monitor.MonitorScreen
import com.example.beaconfinder.ui.saved.SavedBeaconsScreen
import com.example.beaconfinder.ui.scanner.ScannerScreen
import com.example.beaconfinder.ui.settings.SettingsScreen
import com.example.beaconfinder.ui.welcome.WelcomeScreen

private data class BottomNavEntry(val screen: Screen, val label: String, val icon: ImageVector)

private val bottomNavEntries = listOf(
    BottomNavEntry(Screen.Finder, "Finder", Icons.Filled.Radar),
    BottomNavEntry(Screen.Saved, "Saved", Icons.Filled.Bookmark),
    BottomNavEntry(Screen.Monitor, "Monitor", Icons.Filled.Timeline),
    BottomNavEntry(Screen.Settings, "Settings", Icons.Filled.Settings)
)

@Composable
fun BeaconFinderNavHost(
    repository: BeaconRepository,
    settingsRepository: SettingsRepository
) {
    // Wait for the persisted onboarding flag to load before deciding the
    // start destination - NavHost only reads startDestination on its very
    // first composition, so composing it too early would permanently lock
    // in the wrong screen for repeat launches.
    val settings by settingsRepository.settings.collectAsState(initial = null)
    val loadedSettings = settings ?: return

    val navController = rememberNavController()
    val startDestination = if (loadedSettings.hasCompletedOnboarding) Screen.Finder.route else Screen.Welcome.route

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomNavEntries.any { it.screen.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavEntries.forEach { entry ->
                        NavigationBarItem(
                            selected = currentRoute == entry.screen.route,
                            onClick = {
                                navController.navigate(entry.screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(entry.icon, contentDescription = entry.label) },
                            label = { Text(entry.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Welcome.route) {
                WelcomeScreen(
                    settingsRepository = settingsRepository,
                    onContinue = {
                        navController.navigate(Screen.Finder.route) {
                            popUpTo(Screen.Welcome.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Finder.route) {
                ScannerScreen(
                    repository = repository,
                    settingsRepository = settingsRepository,
                    onBeaconClick = { key -> navController.navigate(Screen.Details.createRoute(key)) },
                    onOpenDebug = { navController.navigate(Screen.Debug.route) }
                )
            }
            composable(Screen.Saved.route) {
                SavedBeaconsScreen(
                    repository = repository,
                    onOpenMonitor = {
                        navController.navigate(Screen.Monitor.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable(Screen.Monitor.route) {
                MonitorScreen(repository = repository)
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    settingsRepository = settingsRepository,
                    repository = repository,
                    onOpenDebug = { navController.navigate(Screen.Debug.route) }
                )
            }
            composable(Screen.Debug.route) {
                DebugScreen(repository = repository, onBack = { navController.popBackStack() })
            }
            composable(
                route = Screen.Details.route,
                arguments = listOf(navArgument(Screen.Details.ARG_BEACON_KEY) { type = NavType.StringType })
            ) { entry ->
                val key = entry.arguments?.getString(Screen.Details.ARG_BEACON_KEY).orEmpty()
                DetailsScreen(
                    beaconKey = key,
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

package com.example.beaconfinder.ui.navigation

sealed class Screen(val route: String) {
    data object Welcome : Screen("welcome")
    data object Finder : Screen("finder")
    data object Saved : Screen("saved")
    data object Monitor : Screen("monitor")
    data object Settings : Screen("settings")
    data object Debug : Screen("debug")
    data object Details : Screen("details/{beaconKey}") {
        const val ARG_BEACON_KEY = "beaconKey"
        fun createRoute(beaconKey: String) = "details/$beaconKey"
    }
}

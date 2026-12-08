package com.mge.radiohorizon.ui.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Dashboard : Screen("dashboard")
    object Stations : Screen("stations")
    object Wishlist : Screen("wishlist")
    object Settings : Screen("settings")
}

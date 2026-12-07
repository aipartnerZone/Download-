package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.ui.graphics.vector.ImageVector

object NavRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val CONNECT = "connect"
    const val PERMISSIONS = "permissions"
    const val DOWNLOADING = "downloading"
    const val DOWNLOADS = "downloads"
    const val COMPLETE = "complete"
    const val SETTINGS = "settings"
}

data class BottomNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Matches the 4-tab floating neon bottom navigation bar from the reference design:
 * Home, Connect, Downloads, Settings.
 */
val bottomNavDestinations = listOf(
    BottomNavDestination(
        route = NavRoutes.HOME,
        label = "Home",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_item_home"
    ),
    BottomNavDestination(
        route = NavRoutes.CONNECT,
        label = "Connect",
        selectedIcon = Icons.Rounded.Sync,
        unselectedIcon = Icons.Outlined.Sync,
        testTag = "nav_item_connect"
    ),
    BottomNavDestination(
        route = NavRoutes.DOWNLOADS,
        label = "Downloads",
        selectedIcon = Icons.Rounded.Download,
        unselectedIcon = Icons.Outlined.Download,
        testTag = "nav_item_downloads"
    ),
    BottomNavDestination(
        route = NavRoutes.SETTINGS,
        label = "Settings",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_item_settings"
    )
)

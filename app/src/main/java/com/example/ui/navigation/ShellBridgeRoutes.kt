package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
data object ConnectRoute

@Serializable
data object ScriptsRoute

@Serializable
data object TerminalRoute

@Serializable
data object FeatureRoute

@Serializable
data object HistoryRoute

@Serializable
data object OptimizerRoute

@Serializable
data object SettingsRoute

@Serializable
data object ProductsRoute

@Serializable
data class LicensePackagesRoute(val highlightTier: String? = null)

@Serializable
data object WirelessRoute

@Serializable
data object StandardSuiteRoute

enum class TopLevelDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(
        route = ConnectRoute,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_connect"
    ),
    FEATURE(
        route = FeatureRoute,
        label = "Fitur",
        selectedIcon = Icons.Filled.SportsEsports,
        unselectedIcon = Icons.Outlined.SportsEsports,
        testTag = "nav_feature"
    ),
    TERMINAL(
        route = TerminalRoute,
        label = "Shell",
        selectedIcon = Icons.Filled.Terminal,
        unselectedIcon = Icons.Outlined.Terminal,
        testTag = "nav_terminal"
    ),
    SCRIPTS(
        route = ScriptsRoute,
        label = "Modul",
        selectedIcon = Icons.Filled.Extension,
        unselectedIcon = Icons.Outlined.Extension,
        testTag = "nav_scripts"
    ),
    OPTIMIZER(
        route = OptimizerRoute,
        label = "Boost",
        selectedIcon = Icons.Filled.RocketLaunch,
        unselectedIcon = Icons.Outlined.RocketLaunch,
        testTag = "nav_optimizer"
    ),
    SETTINGS(
        route = SettingsRoute,
        label = "Atur",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
}

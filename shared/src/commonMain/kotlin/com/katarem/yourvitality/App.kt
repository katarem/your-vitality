package com.katarem.yourvitality

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.katarem.yourvitality.navigation.HomeRoute
import com.katarem.yourvitality.navigation.ProfileRoute
import com.katarem.yourvitality.navigation.TopLevelDestination
import com.katarem.yourvitality.ui.home.HomeScreen
import com.katarem.yourvitality.ui.profile.ProfileScreen
import com.katarem.yourvitality.ui.theme.YourVitalityTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun App() {
    YourVitalityTheme {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        Scaffold(
            bottomBar = {
                AppNavigationBar(
                    currentDestination = backStackEntry?.destination,
                    onNavigate = { destination -> navController.navigateToTopLevel(destination) },
                )
            },
            // Each screen draws its own top bar and status bar insets; here only the bottom bar and the side
            // insets (landscape navigation bar, display cutout) are reserved, then consumed for the screens.
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = HomeRoute,
                modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            ) {
                composable<HomeRoute> { HomeScreen() }
                composable<ProfileRoute> { ProfileScreen() }
            }
        }
    }
}

@Composable
private fun AppNavigationBar(
    currentDestination: NavDestination?,
    onNavigate: (TopLevelDestination) -> Unit,
) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentDestination?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(destination) },
                icon = { Icon(painter = painterResource(destination.icon), contentDescription = null) },
                label = { Text(stringResource(destination.label)) },
                modifier = Modifier.testTag(destination.testTag),
            )
        }
    }
}

/** Switches tab keeping a single copy of each tab on the back stack and restoring its state. */
private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

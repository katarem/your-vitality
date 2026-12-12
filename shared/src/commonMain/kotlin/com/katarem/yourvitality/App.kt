package com.katarem.yourvitality

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.katarem.yourvitality.navigation.HomeRoute
import com.katarem.yourvitality.ui.home.HomeScreen
import com.katarem.yourvitality.ui.theme.YourVitalityTheme

@Composable
fun App() {
    YourVitalityTheme {
        val navController = rememberNavController()
        NavHost(navController = navController, startDestination = HomeRoute) {
            composable<HomeRoute> { HomeScreen() }
        }
    }
}

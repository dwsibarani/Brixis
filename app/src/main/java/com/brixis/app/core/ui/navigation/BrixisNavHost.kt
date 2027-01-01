package com.brixis.app.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.brixis.app.feature.game.presentation.GameScreen
import com.brixis.app.feature.history.presentation.HistoryScreen
import com.brixis.app.feature.settings.presentation.SettingsScreen

sealed class BrixisDestination(val route: String) {
    data object Game : BrixisDestination("game")
    data object History : BrixisDestination("history")
    data object Settings : BrixisDestination("settings")
}

@Composable
fun BrixisNavHost(
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = BrixisDestination.Game.route,
        modifier = modifier,
    ) {
        composable(route = BrixisDestination.Game.route) {
            GameScreen(
                onNavigateToHistory = {
                    navController.navigate(BrixisDestination.History.route) {
                        launchSingleTop = true
                    }
                },
                onNavigateToSettings = {
                    navController.navigate(BrixisDestination.Settings.route) {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(route = BrixisDestination.History.route) {
            HistoryScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
            )
        }
        composable(route = BrixisDestination.Settings.route) {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
            )
        }
    }
}

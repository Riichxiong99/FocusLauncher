package com.xiong.focuslauncher.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.xiong.focuslauncher.presentation.focus.FocusScreen
import com.xiong.focuslauncher.presentation.home.HomeScreen
import com.xiong.focuslauncher.presentation.permission.PermissionScreen
import com.xiong.focuslauncher.presentation.permission.hasAllPermissions
import com.xiong.focuslauncher.presentation.settings.AppFrictionScreen
import com.xiong.focuslauncher.presentation.settings.SettingsScreen

sealed class Screen(val route: String) {
    object Permission : Screen("permission")
    object Home : Screen("home")
    object Settings : Screen("settings")
    object AppFriction : Screen("app_friction")
    object Focus : Screen("focus")
}

@Composable
fun NavGraph(navController: NavHostController) {
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(hasAllPermissions(context)) }

    NavHost(
        navController = navController,
        startDestination = if (hasPermission) Screen.Home.route else Screen.Permission.route
    ) {
        composable(Screen.Permission.route) {
            PermissionScreen(
                onPermissionGranted = {
                    hasPermission = true
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Permission.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToAppFriction = { navController.navigate(Screen.AppFriction.route) },
                onNavigateToFocus = { navController.navigate(Screen.Focus.route) }
            )
        }

        composable(Screen.AppFriction.route) {
            AppFrictionScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Focus.route) {
            FocusScreen(
                onSessionStarted = {
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                }
            )
        }
    }
}

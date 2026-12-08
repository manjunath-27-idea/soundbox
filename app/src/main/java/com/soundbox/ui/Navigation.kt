package com.soundbox.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposableScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navDeepLink
import androidx.navigation.compose.rememberNavController
import com.soundbox.service.UpiNotificationListenerService

sealed object Screen {
    object Onboarding { const val route = "onboarding" }
    object Home { const val route = "home" }
    object History { const val route = "history" }
    object Settings { const val route = "settings" }
}

@Composable
fun SoundboxNavHost() {
    val navController = rememberNavController()
    val context = LocalContext.current

    val startDestination = if (
        UpiNotificationListenerService.isListenerEnabled(context)
    ) Screen.Home.route else Screen.Onboarding.route

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = Modifier.fillMaxSize()
    ) {
        composable(
            route = Screen.Onboarding.route,
            deepLinks = listOf(navDeepLink { uriPattern = "soundbox://onboarding" })
        ) {
            OnboardingScreen(navController)
        }
        composable(
            route = Screen.Home.route,
            deepLinks = listOf(navDeepLink { uriPattern = "soundbox://home" })
        ) {
            HomeScreen(navController)
        }
        composable(
            route = Screen.History.route,
            deepLinks = listOf(navDeepLink { uriPattern = "soundbox://history" })
        ) {
            HistoryScreen(navController)
        }
        composable(
            route = Screen.Settings.route,
            deepLinks = listOf(navDeepLink { uriPattern = "soundbox://settings" })
        ) {
            SettingsScreen(navController)
        }
    }
}

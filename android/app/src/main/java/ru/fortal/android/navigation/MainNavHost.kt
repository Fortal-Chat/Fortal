package ru.fortal.android.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ru.fortal.android.feature.communities.presentation.CommunitiesRoute
import ru.fortal.android.feature.home.presentation.HomeScreen

@Composable
fun MainNavHost(
    username: String,
    onLogout: () -> Unit
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = MainDestination.Home
    ) {
        composable<MainDestination.Home> {
            CommunitiesRoute(
                username = username,
                onLogout = onLogout
            )
        }
    }
}
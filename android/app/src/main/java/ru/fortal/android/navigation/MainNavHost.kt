package ru.fortal.android.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import ru.fortal.android.feature.channels.presentation.ChannelsRoute
import ru.fortal.android.feature.communities.presentation.CommunitiesRoute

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
                onLogout = onLogout,
                onOpenCommunity = { community ->
                    navController.navigate(
                        MainDestination.Channels(
                            communityId =  community.id,
                            communityName = community.name,
                            ownerId = community.ownerId
                        )
                    ) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<MainDestination.Channels> { backStackEntry ->
            val route = backStackEntry.toRoute<MainDestination.Channels>()

            ChannelsRoute(
                communityId = route.communityId,
                communityName = route.communityName,
                ownerId = route.ownerId,
                onBack = {
                    navController.popBackStack()
                },
                onLogout = onLogout
            )
        }
    }
}
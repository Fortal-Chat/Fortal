package ru.fortal.android.navigation

import kotlinx.serialization.Serializable

sealed interface AuthDestination {

    @Serializable
    data object Login : AuthDestination

    @Serializable
    data object Register : AuthDestination
}

sealed interface MainDestination {

    @Serializable
    data object Home : MainDestination
}

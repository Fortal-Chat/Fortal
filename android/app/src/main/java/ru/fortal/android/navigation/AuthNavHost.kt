package ru.fortal.android.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ru.fortal.android.feature.auth.presentation.login.LoginScreen
import ru.fortal.android.feature.auth.presentation.login.LoginUiState
import ru.fortal.android.feature.auth.presentation.login.LoginViewModel
import ru.fortal.android.feature.auth.presentation.register.RegisterScreen
import ru.fortal.android.feature.auth.presentation.register.RegisterUiState
import ru.fortal.android.feature.auth.presentation.register.RegisterViewModel
import ru.fortal.android.feature.auth.presentation.toUiText

@Composable
fun AuthNavHost(
    onAuthenticated: (String) -> Unit
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = AuthDestination.Login
    ) {
        composable<AuthDestination.Login> {
            val viewModel: LoginViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                viewModel.clearError()
            }

            if (state is LoginUiState.Success) {
                val username = (state as LoginUiState.Success).username

                LaunchedEffect(username) {
                    onAuthenticated(username)
                }
            }

            LoginScreen(
                isLoading = state is LoginUiState.Loading ||
                        state is LoginUiState.Success,
                error = (state as? LoginUiState.Error)
                    ?.error
                    ?.toUiText(),
                onLogin = viewModel::login,
                onRegisterClick = {
                    navController.navigate(
                        AuthDestination.Register
                    ) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<AuthDestination.Register> {
            val viewModel: RegisterViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                viewModel.clearError()
            }

            if (state is RegisterUiState.Success) {
                val username = (state as RegisterUiState.Success).username

                LaunchedEffect(username) {
                    onAuthenticated(username)
                }
            }

            RegisterScreen(
                isLoading = state is RegisterUiState.Loading ||
                        state is RegisterUiState.Success,
                error = (state as? RegisterUiState.Error)
                    ?.error
                    ?.toUiText(),
                onRegister = viewModel::register,
                onLoginClick = {
                    navController.popBackStack()
                }
            )
        }
    }
}
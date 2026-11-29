package ru.fortal.android.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.fortal.android.R
import ru.fortal.android.feature.auth.presentation.session.SessionUiState
import ru.fortal.android.feature.auth.presentation.session.SessionViewModel
import ru.fortal.android.feature.auth.presentation.toUiText

@Composable
fun AppRoot(
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    val sessionState by sessionViewModel.uiState
        .collectAsStateWithLifecycle()

    when (val state = sessionState) {
        SessionUiState.Checking,
        SessionUiState.LoggingOut -> {
            SessionLoadingScreen()
        }

        SessionUiState.Unauthenticated -> {
            AuthNavHost(
                onAuthenticated = sessionViewModel::onAuthenticated
            )
        }

        is SessionUiState.Authenticated -> {
            MainNavHost(
                username = state.username,
                onLogout = sessionViewModel::logout
            )
        }

        is SessionUiState.Error -> {
            SessionErrorScreen(
                message = state.error.toUiText().asString(),
                onRetry = sessionViewModel::restoreSession,
                onLogout = sessionViewModel::logout
            )
        }
    }
}

@Composable
private fun SessionLoadingScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()

        Spacer(Modifier.height(16.dp))

        Text(stringResource(R.string.auth_checking_session))
    }
}

@Composable
private fun SessionErrorScreen(
    message: String,
    onRetry: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message)

        Spacer(Modifier.height(16.dp))

        Button(onClick = onRetry) {
            Text(stringResource(R.string.auth_retry_button))
        }

        TextButton(onClick = onLogout) {
            Text(stringResource(R.string.auth_logout_button))
        }
    }
}


package ru.fortal.android.feature.auth.presentation.register

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import ru.fortal.android.R
import ru.fortal.android.core.ui.UiText

@Composable
fun RegisterScreen(
    isLoading: Boolean,
    error: UiText?,
    onRegister: (String, String, String) -> Unit,
    onLoginClick: () -> Unit
) {
    var username by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    val normalizedUsername = username.trim()
    val normalizedEmail = email.trim()

    val usernameValid = normalizedUsername.matches(
        Regex("^[a-zA-Z0-9_.-]{4,32}$")
    )

    val allowedPasswordCharacters =
        "abcdefghijklmnopqrstuvwxyz" +
                "ABCDEFGHIJKLMNOPQRSTUVWXYZ" +
                "0123456789_.-?/\\%*@\$#~!()"

    val passwordValid =
        password.length in 8..72 &&
                password.all { it in allowedPasswordCharacters }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.auth_app_title),
            style = MaterialTheme.typography.headlineLarge
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.auth_register_title)
        )

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = {
                Text(stringResource(R.string.auth_username_field))
            },
            supportingText = {
                Text(stringResource(R.string.auth_username_hint))
            },
            singleLine = true,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = {
                Text(stringResource(R.string.auth_email_field))
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            singleLine = true,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = {
                Text(stringResource(R.string.auth_password_field))
            },
            supportingText = {
                Text(stringResource(R.string.auth_password_hint))
            },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),
            singleLine = true,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        error?.let { uiText ->
            Spacer(Modifier.height(12.dp))

            Text(
                text = uiText.asString(),
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                onRegister(
                    normalizedUsername,
                    normalizedEmail,
                    password
                )
            },
            enabled = !isLoading &&
                    usernameValid &&
                    normalizedEmail.isNotBlank() &&
                    passwordValid,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    stringResource(R.string.auth_register_button)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        TextButton(
            onClick = onLoginClick,
            enabled = !isLoading
        ) {
            Text(
                stringResource(R.string.auth_go_to_login)
            )
        }
    }
}

package ru.fortal.android.feature.auth.presentation

import ru.fortal.android.R
import ru.fortal.android.core.ui.UiText
import ru.fortal.android.domain.model.AuthError

fun AuthError.toUiText(): UiText = when (this) {

    AuthError.InvalidCredentials ->
        UiText.StringResource(
            R.string.error_invalid_credentials
        )

    AuthError.UsernameTaken ->
        UiText.StringResource(
            R.string.error_username_taken
        )

    AuthError.EmailTaken ->
        UiText.StringResource(
            R.string.error_email_taken
        )

    AuthError.ValidationError ->
        UiText.StringResource(
            R.string.error_validation
        )

    AuthError.Unauthorized ->
        UiText.StringResource(
            R.string.error_unauthorized
        )

    AuthError.NetworkError ->
        UiText.StringResource(
            R.string.error_network
        )

    AuthError.ServerError ->
        UiText.StringResource(
            R.string.error_server
        )

    AuthError.UnknownError ->
        UiText.StringResource(
            R.string.error_unknown
        )

    AuthError.ChannelNameTaken ->
        UiText.StringResource(
            R.string.error_channel_name_taken
        )

    AuthError.Forbidden ->
        UiText.StringResource(
            R.string.error_forbidden
        )

    AuthError.NotFound ->
        UiText.StringResource(
            R.string.error_not_found
        )

}
package ru.fortal.android.domain.validation

object AuthValidator {

    private val usernameRegex =
        Regex("^[a-zA-Z0-9_.-]{4,32}$")

    private val allowedPasswordCharacters =
        "abcdefghijklmnopqrstuvwxyz" +
                "ABCDEFGHIJKLMNOPQRSTUVWXYZ" +
                "0123456789_.-?/\\%*@\$#~!()"

    fun isValidUsername(username: String): Boolean {
        return username.trim().matches(usernameRegex)
    }

    fun isValidEmail(email: String): Boolean {
        val normalized = email.trim()

        // Только базовая клиентская проверка
        // Полную проверку выполняет сервер
        return normalized.isNotEmpty() &&
                normalized == email.trim() &&
                normalized.count { it == '@' } == 1 &&
                normalized.substringBefore('@').isNotEmpty() &&
                normalized.substringAfter('@').isNotEmpty() &&
                normalized.none { it.isWhitespace() }
    }

    fun isValidPassword(password: String): Boolean {
        return password.length in 8..72 &&
                password.all {
                    it in allowedPasswordCharacters
                }
    }

    fun isValidLogin(
        login: String,
        password: String
    ): Boolean {
        return login.trim().isNotBlank() &&
                password.isNotBlank()
    }

    fun isValidRegistration(
        username: String,
        email: String,
        password: String
    ): Boolean {
        return isValidUsername(username) &&
                isValidEmail(email) &&
                isValidPassword(password)
    }
}
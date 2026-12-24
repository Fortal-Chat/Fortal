package ru.fortal.android.domain.validation

object ChannelNameValidator {

    private val NAME_PATTERN = Regex("^[a-z0-9_-]{1,32}$")

    fun isValid(name: String): Boolean {
        return NAME_PATTERN.matches(name)
    }
}
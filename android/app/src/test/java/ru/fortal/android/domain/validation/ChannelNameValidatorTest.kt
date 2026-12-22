package ru.fortal.android.domain.validation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelNameValidatorTest {

    @Test
    fun `accepts valid names`() {
        val names = listOf(
            "a",
            "general",
            "off-topic",
            "text_1",
            "a".repeat(32)
        )

        names.forEach {
            assertTrue(
                ChannelNameValidator.isValid(it)
            )
        }
    }

    @Test
    fun `rejects invalid names`() {
        val names = listOf(
            "",
            " ",
            "General",
            "my channel",
            "канал",
            "hello!",
            "a".repeat(33)
        )

        names.forEach {
            assertFalse(
                ChannelNameValidator.isValid(it)
            )
        }
    }
}


package ru.fortal.android.domain.validation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun `username accepts allowed characters`() {
        assertTrue(AuthValidator.isValidUsername("alice"))
        assertTrue(AuthValidator.isValidUsername("alice.test"))
        assertTrue(AuthValidator.isValidUsername("alice-test"))
        assertTrue(AuthValidator.isValidUsername("alice_123"))
        assertTrue(AuthValidator.isValidUsername("1234"))
    }

    @Test
    fun `username accepts boundary lengths`() {
        assertTrue(
            AuthValidator.isValidUsername("a".repeat(4))
        )
        assertTrue(
            AuthValidator.isValidUsername("a".repeat(32))
        )
    }

    @Test
    fun `username rejects invalid lengths`() {
        assertFalse(
            AuthValidator.isValidUsername("abc")
        )
        assertFalse(
            AuthValidator.isValidUsername("a".repeat(33))
        )
    }

    @Test
    fun `username rejects invalid characters`() {
        assertFalse(AuthValidator.isValidUsername("user name"))
        assertFalse(AuthValidator.isValidUsername("алиса"))
        assertFalse(AuthValidator.isValidUsername("alice@home"))
    }

    @Test
    fun `username trims surrounding whitespace`() {
        assertTrue(
            AuthValidator.isValidUsername("  alice  ")
        )
    }

    @Test
    fun `password accepts boundary lengths`() {
        assertTrue(
            AuthValidator.isValidPassword("a".repeat(8))
        )
        assertTrue(
            AuthValidator.isValidPassword("a".repeat(72))
        )
    }

    @Test
    fun `password rejects invalid lengths`() {
        assertFalse(
            AuthValidator.isValidPassword("a".repeat(7))
        )
        assertFalse(
            AuthValidator.isValidPassword("a".repeat(73))
        )
    }

    @Test
    fun `password accepts API v1 special characters`() {
        assertTrue(
            AuthValidator.isValidPassword(
                "Aa1_.-?/\\%*@\$#~!()"
            )
        )
    }

    @Test
    fun `password rejects spaces and unicode`() {
        assertFalse(
            AuthValidator.isValidPassword("password 123")
        )
        assertFalse(
            AuthValidator.isValidPassword("пароль123")
        )
        assertFalse(
            AuthValidator.isValidPassword("password😊")
        )
    }

    @Test
    fun `password is not trimmed`() {
        assertFalse(
            AuthValidator.isValidPassword(" password123 ")
        )
    }

    @Test
    fun `email accepts basic valid address`() {
        assertTrue(
            AuthValidator.isValidEmail("alice@example.com")
        )
        assertTrue(
            AuthValidator.isValidEmail("  alice@example.com  ")
        )
    }

    @Test
    fun `email rejects obviously invalid address`() {
        assertFalse(AuthValidator.isValidEmail(""))
        assertFalse(AuthValidator.isValidEmail("alice"))
        assertFalse(AuthValidator.isValidEmail("@example.com"))
        assertFalse(AuthValidator.isValidEmail("alice@"))
        assertFalse(AuthValidator.isValidEmail("alice @example.com"))
    }

    @Test
    fun `login requires both fields`() {
        assertTrue(
            AuthValidator.isValidLogin("alice", "password123")
        )
        assertTrue(
            AuthValidator.isValidLogin(
                "alice@example.com",
                "password123"
            )
        )

        assertFalse(
            AuthValidator.isValidLogin("", "password123")
        )
        assertFalse(
            AuthValidator.isValidLogin("alice", "")
        )
        assertFalse(
            AuthValidator.isValidLogin("   ", "password123")
        )
    }

    @Test
    fun `registration requires all valid fields`() {
        assertTrue(
            AuthValidator.isValidRegistration(
                "alice",
                "alice@example.com",
                "password123"
            )
        )

        assertFalse(
            AuthValidator.isValidRegistration(
                "abc",
                "alice@example.com",
                "password123"
            )
        )

        assertFalse(
            AuthValidator.isValidRegistration(
                "alice",
                "invalid-email",
                "password123"
            )
        )

        assertFalse(
            AuthValidator.isValidRegistration(
                "alice",
                "alice@example.com",
                "123"
            )
        )
    }
}

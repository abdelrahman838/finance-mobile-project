package com.example.mobilefinance

import com.example.mobilefinance.ui.screens.login.PasswordHasher
import com.example.mobilefinance.ui.screens.login.normalizeEmail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-logic JUnit tests for [PasswordHasher] and [normalizeEmail].
 * SHA-256 is deterministic, so these assert against published test vectors and
 * against the hasher's own invariants (length, charset, stability).
 */
class PasswordHasherTest {

    @Test
    fun hash_matchesKnownSha256VectorForEmptyString() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            PasswordHasher.hash("")
        )
    }

    @Test
    fun hash_matchesKnownSha256VectorForAbc() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            PasswordHasher.hash("abc")
        )
    }

    @Test
    fun hash_isDeterministicForTheSameInput() {
        assertEquals(PasswordHasher.hash("password123"), PasswordHasher.hash("password123"))
    }

    @Test
    fun hash_differsForDifferentInput() {
        assertNotEquals(PasswordHasher.hash("password123"), PasswordHasher.hash("password124"))
    }

    @Test
    fun hash_isAlwaysSixtyFourLowercaseHexChars() {
        val digest = PasswordHasher.hash("a totally different password")
        assertEquals(64, digest.length)
        assertTrue(digest.matches(Regex("[0-9a-f]{64}")))
    }

    @Test
    fun normalizeEmail_trimsWhitespaceAndLowercases() {
        assertEquals("foo@bar.com", normalizeEmail("  Foo@Bar.COM "))
    }

    @Test
    fun normalizeEmail_leavesAnAlreadyCleanEmailUnchanged() {
        assertEquals("alex@example.com", normalizeEmail("alex@example.com"))
    }
}

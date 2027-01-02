package com.example

import com.example.core.RateLimitDecision
import com.example.core.SlidingWindowRateLimiter
import com.example.data.AuthHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidationTest {

    @Test
    fun validateDisplayName_requiresValidName() {
        assertNotNull(AuthHelper.validateDisplayName(""))
        assertNotNull(AuthHelper.validateDisplayName("   "))
        assertNotNull(AuthHelper.validateDisplayName("A"))
        assertNull(AuthHelper.validateDisplayName("Ahmet Yılmaz"))
        assertNull(AuthHelper.validateDisplayName("  Zeynep Kaya  "))
        assertNotNull(AuthHelper.validateDisplayName("a".repeat(AuthHelper.MAX_NAME_LENGTH + 1)))
    }

    @Test
    fun validateEmail_acceptsValidAndRejectsInvalidFormats() {
        assertTrue(AuthHelper.validateEmail("ogrenci@fikirden.edu.tr"))
        assertTrue(AuthHelper.validateEmail("  veli.ad+1@gmail.com  "))
        assertFalse(AuthHelper.validateEmail(""))
        assertFalse(AuthHelper.validateEmail("gecersiz-eposta"))
        assertFalse(AuthHelper.validateEmail("eksik@domain"))
        assertFalse(AuthHelper.validateEmail("@domain.com"))
        assertFalse(AuthHelper.validateEmail("bosluk var@gmail.com"))
    }

    @Test
    fun validatePassword_enforcesLengthRules() {
        assertNotNull(AuthHelper.validatePassword(""))
        assertNotNull(AuthHelper.validatePassword("1234567"))
        assertNull(AuthHelper.validatePassword("12345678"))
        assertNull(AuthHelper.validatePassword("GucluSifre!2027"))
        assertNotNull(AuthHelper.validatePassword("a".repeat(AuthHelper.MAX_PASSWORD_LENGTH + 1)))
    }

    @Test
    fun validateConfirmPassword_detectsMismatch() {
        assertNotNull(AuthHelper.validateConfirmPassword("GucluSifre1", ""))
        assertNotNull(AuthHelper.validateConfirmPassword("GucluSifre1", "GucluSifre2"))
        assertNull(AuthHelper.validateConfirmPassword("GucluSifre1", "GucluSifre1"))
    }

    @Test
    fun authRateLimiter_blocksRapidBurstsAndRecovers() {
        var now = 0L
        val limiter = SlidingWindowRateLimiter(
            maxRequests = 8,
            windowMillis = 60_000L,
            minIntervalMillis = 1_000L,
            clock = { now }
        )

        assertTrue(limiter.tryAcquire() is RateLimitDecision.Allowed)
        now = 400L
        val tooFast = limiter.tryAcquire()
        assertTrue(tooFast is RateLimitDecision.Rejected)
        assertEquals(1, (tooFast as RateLimitDecision.Rejected).retryAfterSeconds)

        repeat(7) { idx ->
            now = (idx + 2) * 1_500L
            assertTrue(limiter.tryAcquire() is RateLimitDecision.Allowed)
        }

        now = 20_000L
        assertTrue(limiter.tryAcquire() is RateLimitDecision.Rejected)

        now = 65_000L
        assertTrue(limiter.tryAcquire() is RateLimitDecision.Allowed)
    }
}

package com.example

import com.example.core.AppPreferences
import com.example.core.AppThemeMode
import com.example.core.RateLimitDecision
import com.example.core.SlidingWindowRateLimiter
import com.example.data.PrivacyRequestType
import com.example.ui.screens.LegalDocType
import com.example.ui.screens.LegalDocsContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityAndPrivacyTest {

    @Test
    fun rateLimiter_enforcesBurstMinIntervalAndWindowReset() {
        var now = 1_000L
        val limiter = SlidingWindowRateLimiter(
            maxRequests = 2,
            windowMillis = 10_000L,
            minIntervalMillis = 2_000L,
            clock = { now }
        )

        assertTrue(limiter.tryAcquire() is RateLimitDecision.Allowed)

        // Too soon (under 2s minimum gap)
        now = 2_500L
        val tooSoon = limiter.tryAcquire()
        assertTrue(tooSoon is RateLimitDecision.Rejected)
        assertEquals(1, (tooSoon as RateLimitDecision.Rejected).retryAfterSeconds)

        // Allowed after 2s gap
        now = 3_100L
        assertTrue(limiter.tryAcquire() is RateLimitDecision.Allowed)

        // Over maxRequests within 10s window
        now = 6_000L
        val overLimit = limiter.tryAcquire()
        assertTrue(overLimit is RateLimitDecision.Rejected)

        // First request expires after 10s window
        now = 11_100L
        assertTrue(limiter.tryAcquire() is RateLimitDecision.Allowed)
    }

    @Test
    fun appPreferences_usesSafeDefaults() {
        val defaults = AppPreferences()
        assertEquals(AppThemeMode.LIGHT, defaults.themeMode)
        assertTrue(defaults.examRemindersEnabled)
        assertFalse(defaults.aiConsentGranted)
        assertFalse(defaults.diagnosticLogsEnabled)
        assertEquals("tr", defaults.languageCode)
    }

    @Test
    fun appThemeMode_fromRawFallsBackToLight() {
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromRaw("DARK"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromRaw("SYSTEM"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromRaw("UNKNOWN"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromRaw(null))
    }

    @Test
    fun privacyRequestType_fromRawFallsBackToDataAccess() {
        assertEquals(PrivacyRequestType.DATA_DELETION, PrivacyRequestType.fromRaw("DATA_DELETION"))
        assertEquals(PrivacyRequestType.OBJECTION, PrivacyRequestType.fromRaw("OBJECTION"))
        assertEquals(PrivacyRequestType.DATA_ACCESS, PrivacyRequestType.fromRaw("INVALID"))
    }

    @Test
    fun legalDocs_allPresentAndExplicitlyMarkMissingControllerInfo() {
        LegalDocType.entries.forEach { doc ->
            val body = LegalDocsContent.bodyFor(doc)
            assertTrue("Legal doc ${doc.name} should not be blank", body.isNotBlank())
            assertTrue(
                "Legal doc ${doc.name} must explicitly flag missing details with [EKLENECEK",
                body.contains("[EKLENECEK")
            )
            assertTrue(
                "Legal doc ${doc.name} should clearly note draft status",
                body.contains("Taslak Sürüm")
            )
        }
    }
}

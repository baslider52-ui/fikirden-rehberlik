package com.example

import com.example.core.AppPreferences
import com.example.core.AppThemeMode
import com.example.core.RateLimitDecision
import com.example.core.SlidingWindowRateLimiter
import com.example.data.PrivacyRequestType
import com.example.model.AnswerChangeEvent
import com.example.model.AnswerChangeSummary
import com.example.model.CurriculumNodeRef
import com.example.model.ErrorCategory
import com.example.model.StudentHomePriority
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

        now = 2_500L
        val tooSoon = limiter.tryAcquire()
        assertTrue(tooSoon is RateLimitDecision.Rejected)
        assertEquals(1, (tooSoon as RateLimitDecision.Rejected).retryAfterSeconds)

        now = 3_100L
        assertTrue(limiter.tryAcquire() is RateLimitDecision.Allowed)

        now = 6_000L
        val overLimit = limiter.tryAcquire()
        assertTrue(overLimit is RateLimitDecision.Rejected)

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
    fun legalDocs_allEightPresentDraftMarkedAndFreeOfGitHubReferences() {
        assertEquals(8, LegalDocType.entries.size)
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
            assertFalse(
                "Legal doc ${doc.name} must not expose GitHub address/name",
                body.lowercase().contains("github")
            )
            assertFalse(
                "Legal doc ${doc.name} must use new brand Fikirden Mentör",
                body.contains("Fikirden Rehberlik")
            )
        }
    }

    @Test
    fun errorCategory_containsAllTenCoreTypesAndHandlesUncertainty() {
        assertEquals(10, ErrorCategory.coreCategories.size)
        assertEquals(ErrorCategory.NEGATIVE_STEM_MISSED, ErrorCategory.fromLabel("Olumsuz soru kökünü kaçırma"))
        assertEquals(ErrorCategory.QUESTION_MISINTERPRETATION, ErrorCategory.fromLabel("Soruyu yanlış yorumlama"))
        assertEquals(ErrorCategory.WRONG_FORMULA, ErrorCategory.fromLabel("Yanlış formül kullanımı"))
        assertEquals(ErrorCategory.CONCEPT_CONFUSION, ErrorCategory.fromLabel("Kavramları karıştırma"))
        assertEquals(ErrorCategory.MISSED_KEY_INFO, ErrorCategory.fromLabel("Önemli bilgiyi kaçırma"))
        assertEquals(ErrorCategory.WRONG_METHOD, ErrorCategory.fromLabel("Yanlış yöntem"))
        assertEquals(ErrorCategory.UNCERTAIN, ErrorCategory.fromLabel(""))
        assertEquals(ErrorCategory.UNCERTAIN, ErrorCategory.fromLabel("tanımlanamadı"))
    }

    @Test
    fun answerChangeSummary_recordsFactualSequenceWithoutDiagnosis() {
        val summary = AnswerChangeSummary.fromEvents(
            events = listOf(AnswerChangeEvent("A", "B", elapsedSeconds = 12)),
            initialOption = "A",
            finalOption = "B"
        )
        assertEquals(1, summary.totalChanges)
        assertEquals("B", summary.finalOption)
        assertTrue(summary.factualNote.contains("A → B"))
        assertTrue(summary.factualNote.contains("tek başına yeterli değildir"))
    }

    @Test
    fun curriculumHierarchyAndHomePriority_matchSpecification() {
        val node = CurriculumNodeRef(
            subject = "Matematik",
            unit = "Üslü İfadeler",
            topic = "Negatif Üs",
            subTopic = "İşaret Kuralları"
        )
        assertEquals("Matematik → Üslü İfadeler → Negatif Üs → İşaret Kuralları", node.formattedPath())
        assertEquals(6, StudentHomePriority.entries.size)
        assertEquals(StudentHomePriority.DAILY_SUMMARY, StudentHomePriority.entries.first())
    }
}

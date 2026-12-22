package com.example

import com.example.core.AppVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {

    @Test
    fun initialVersion_isV1_0_0() {
        assertEquals("v1.0.0", AppVersion.INITIAL.formatted())
        assertEquals(1, AppVersion.INITIAL.major)
        assertEquals(0, AppVersion.INITIAL.minor)
        assertEquals(0, AppVersion.INITIAL.patch)
        assertEquals("v1.0.0", AppVersion.CURRENT.formatted())
    }

    @Test
    fun next_incrementsPatchWithinRange() {
        assertEquals("v1.0.1", AppVersion.nextVersion("v1.0.0"))
        assertEquals("v1.0.2", AppVersion.nextVersion("v1.0.1"))
        assertEquals("v1.0.12", AppVersion.nextVersion("v1.0.11"))
        assertEquals("v1.7.6", AppVersion.nextVersion("v1.7.5"))
    }

    @Test
    fun next_rollsOverPatchToMinorAt12() {
        assertEquals("v1.1.0", AppVersion.nextVersion("v1.0.12"))
        assertEquals("v1.6.0", AppVersion.nextVersion("v1.5.12"))
        assertEquals("v1.21.0", AppVersion.nextVersion("v1.20.12"))
    }

    @Test
    fun next_rollsOverMinorAndPatchToMajorAt21_12() {
        assertEquals("v2.0.0", AppVersion.nextVersion("v1.21.12"))
        assertEquals("v2.0.1", AppVersion.nextVersion("v2.0.0"))
    }

    @Test
    fun next_appliesSameRulesAcrossAllMajorVersions() {
        assertEquals("v2.1.0", AppVersion.nextVersion("v2.0.12"))
        assertEquals("v2.21.0", AppVersion.nextVersion("v2.20.12"))
        assertEquals("v3.0.0", AppVersion.nextVersion("v2.21.12"))
        assertEquals("v10.0.0", AppVersion.nextVersion("v9.21.12"))
        assertEquals("v10.1.0", AppVersion.nextVersion("v10.0.12"))
        assertEquals("v100.0.0", AppVersion.nextVersion("v99.21.12"))
    }

    @Test
    fun sequentialRollover_fullMajorCycleMatchesExpectedStepCount() {
        // Her ana sürümde 22 orta sürüm (0..21) × 13 yama sürümü (0..12) = 286 sürüm bulunur.
        var version = AppVersion.INITIAL
        val expectedStepsPerMajor = (AppVersion.MAX_MINOR + 1) * (AppVersion.MAX_PATCH + 1)
        assertEquals(286, expectedStepsPerMajor)

        repeat(expectedStepsPerMajor - 1) {
            val next = version.next()
            assertTrue("Sonraki sürüm mevcut sürümden büyük olmalıdır", next > version)
            assertTrue("Yama aralığı 0..12", next.patch in 0..AppVersion.MAX_PATCH)
            assertTrue("Orta aralığı 0..21", next.minor in 0..AppVersion.MAX_MINOR)
            version = next
        }
        assertEquals("v1.21.12", version.formatted())
        assertEquals("v2.0.0", version.next().formatted())
    }

    @Test
    fun parse_acceptsWhitespaceAndValidBoundaries() {
        assertEquals(AppVersion(1, 0, 0), AppVersion.parse("  v1.0.0  "))
        assertEquals(AppVersion(1, 21, 12), AppVersion.parse("v1.21.12"))
        assertEquals(AppVersion(12, 0, 12), AppVersion.parse("v12.0.12"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun constructor_rejectsPatchAbove12() {
        AppVersion(1, 0, 13)
    }

    @Test(expected = IllegalArgumentException::class)
    fun constructor_rejectsNegativePatch() {
        AppVersion(1, 0, -1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun constructor_rejectsMinorAbove21() {
        AppVersion(1, 22, 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun constructor_rejectsNegativeMinor() {
        AppVersion(1, -1, 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun constructor_rejectsZeroMajor() {
        AppVersion(0, 0, 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun parse_rejectsMissingVPrefix() {
        AppVersion.parse("1.0.0")
    }

    @Test(expected = IllegalArgumentException::class)
    fun parse_rejectsPatchOutOfRange() {
        AppVersion.parse("v1.0.13")
    }

    @Test(expected = IllegalArgumentException::class)
    fun parse_rejectsMinorOutOfRange() {
        AppVersion.parse("v1.22.0")
    }

    @Test(expected = IllegalArgumentException::class)
    fun parse_rejectsLeadingZeros() {
        AppVersion.parse("v01.00.00")
    }

    @Test(expected = IllegalArgumentException::class)
    fun parse_rejectsExtraSegments() {
        AppVersion.parse("v1.0.0.1")
    }

    @Test(expected = IllegalArgumentException::class)
    fun parse_rejectsNonNumericInput() {
        AppVersion.parse("v1.a.0")
    }

    @Test(expected = IllegalArgumentException::class)
    fun parse_rejectsEmptyString() {
        AppVersion.parse("")
    }
}

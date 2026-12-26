package com.example

import com.example.core.AppUpdateManager
import com.example.core.FcmTokenManager
import com.example.core.UpdateSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateManagerTest {

    @Test
    fun isNewerVersion_detectsNewPatchMinorAndMajor() {
        assertTrue(AppUpdateManager.isNewerVersion("v1.0.1", "v1.0.0"))
        assertTrue(AppUpdateManager.isNewerVersion("v1.1.0", "v1.0.12"))
        assertTrue(AppUpdateManager.isNewerVersion("v2.0.0", "v1.21.12"))
        assertTrue(AppUpdateManager.isNewerVersion("1.2.3", "v1.2.2"))
    }

    @Test
    fun isNewerVersion_rejectsEqualAndDowngrade() {
        assertFalse(AppUpdateManager.isNewerVersion("v1.0.0", "v1.0.0"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.0.5", "v1.0.6"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.0.12", "v1.1.0"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.21.12", "v2.0.0"))
    }

    @Test
    fun isNewerVersion_rejectsInvalidTags() {
        assertFalse(AppUpdateManager.isNewerVersion("latest", "v1.0.0"))
        assertFalse(AppUpdateManager.isNewerVersion("", "v1.0.0"))
    }

    @Test
    fun isValidRepo_validatesOwnerRepoFormat() {
        assertTrue(AppUpdateManager.isValidRepo("kullanici/fikirden-rehberlik"))
        assertTrue(AppUpdateManager.isValidRepo("My_Org/App.Android-1"))
        assertFalse(AppUpdateManager.isValidRepo(""))
        assertFalse(AppUpdateManager.isValidRepo("sadece-repo"))
        assertFalse(AppUpdateManager.isValidRepo("https://github.com/a/b"))
        assertFalse(AppUpdateManager.isValidRepo("a/b/c"))
    }

    @Test
    fun evaluateSeverity_usesCentralMinSupportedVersionOnly() {
        assertEquals(UpdateSeverity.OPTIONAL, AppUpdateManager.evaluateSeverity("v1.0.0", ""))
        assertEquals(UpdateSeverity.OPTIONAL, AppUpdateManager.evaluateSeverity("v1.2.0", "v1.2.0"))
        assertEquals(UpdateSeverity.OPTIONAL, AppUpdateManager.evaluateSeverity("v1.3.0", "v1.2.0"))
        assertEquals(UpdateSeverity.CRITICAL, AppUpdateManager.evaluateSeverity("v1.1.0", "v1.2.0"))
        assertEquals(UpdateSeverity.CRITICAL, AppUpdateManager.evaluateSeverity("v1.0.12", "v2.0.0"))
    }

    @Test
    fun isSafeGitHubUrl_enforcesHttpsAndAllowlistedHosts() {
        assertTrue(
            AppUpdateManager.isSafeGitHubUrl(
                "https://github.com/org/repo/releases/tag/v1.0.1",
                expectedRepo = "org/repo"
            )
        )
        assertTrue(
            AppUpdateManager.isSafeGitHubUrl(
                "https://release-assets.githubusercontent.com/abc/app.apk",
                expectedRepo = "org/repo"
            )
        )
        assertTrue(
            AppUpdateManager.isSafeGitHubUrl(
                "https://objects.githubusercontent.com/abc/app.apk"
            )
        )
        assertFalse(
            AppUpdateManager.isSafeGitHubUrl(
                "http://github.com/org/repo/releases/tag/v1.0.1",
                expectedRepo = "org/repo"
            )
        )
        assertFalse(
            AppUpdateManager.isSafeGitHubUrl(
                "https://evil.example.com/org/repo/app.apk"
            )
        )
        assertFalse(
            AppUpdateManager.isSafeGitHubUrl(
                "https://github.com/other/repo/releases/tag/v1.0.1",
                expectedRepo = "org/repo"
            )
        )
    }

    @Test
    fun isRepoScopedDownloadUrl_rejectsCrossRepoDownloads() {
        assertTrue(
            AppUpdateManager.isRepoScopedDownloadUrl(
                "https://github.com/org/repo/releases/download/v1.0.1/app.apk",
                expectedRepo = "org/repo"
            )
        )
        assertFalse(
            AppUpdateManager.isRepoScopedDownloadUrl(
                "https://github.com/other/repo/releases/download/v1.0.1/app.apk",
                expectedRepo = "org/repo"
            )
        )
        assertFalse(
            AppUpdateManager.isRepoScopedDownloadUrl(
                "https://github.com/org/repo/archive/main.zip",
                expectedRepo = "org/repo"
            )
        )
    }

    @Test
    fun sha256Helpers_parseAndVerifyCorrectly() {
        val sample = "Fikirden Rehberlik APK Payload".toByteArray()
        val expectedHex = MessageDigest.getInstance("SHA-256")
            .digest(sample)
            .joinToString("") { "%02x".format(it) }

        assertEquals(expectedHex, AppUpdateManager.parseDigestSha256("sha256:${expectedHex.uppercase()}"))
        assertNull(AppUpdateManager.parseDigestSha256("md5:1234"))
        assertNull(AppUpdateManager.parseDigestSha256("sha256:short"))

        val checksumFile = """
            $expectedHex  fikirden-rehberlik-v1.0.2.apk
            ${"0".repeat(64)}  other-file.apk
        """.trimIndent()
        assertEquals(
            expectedHex,
            AppUpdateManager.parseSha256FileContent(checksumFile, "fikirden-rehberlik-v1.0.2.apk")
        )
        // Multi-line file without matching filename must return null instead of wrong hash
        assertNull(
            AppUpdateManager.parseSha256FileContent(checksumFile, "missing-file.apk")
        )
        // Single-line checksum file works even without filename
        assertEquals(
            expectedHex,
            AppUpdateManager.parseSha256FileContent(expectedHex, "any.apk")
        )

        assertTrue(AppUpdateManager.isKnownSemver("v1.0.5"))
        assertTrue(AppUpdateManager.isKnownSemver("1.2.3"))
        assertFalse(AppUpdateManager.isKnownSemver("latest"))
        assertFalse(AppUpdateManager.isKnownSemver(""))

        assertTrue(AppUpdateManager.verifyBytesSha256(sample, expectedHex))
        assertFalse(AppUpdateManager.verifyBytesSha256(sample + 1, expectedHex))
    }

    @Test
    fun parseReleaseJson_extractsApkSha256AndFlags() {
        val digestHex = "a".repeat(64)
        val raw = """
            {
              "tag_name": "v1.0.5",
              "name": "Fikirden Rehberlik v1.0.5",
              "body": "Performans iyilestirmeleri",
              "html_url": "https://github.com/org/repo/releases/tag/v1.0.5",
              "published_at": "2026-12-26T12:00:00Z",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "fikirden-rehberlik-v1.0.5.apk",
                  "size": 12345678,
                  "digest": "sha256:$digestHex",
                  "browser_download_url": "https://github.com/org/repo/releases/download/v1.0.5/fikirden-rehberlik-v1.0.5.apk"
                },
                {
                  "name": "fikirden-rehberlik-v1.0.5.apk.sha256",
                  "size": 100,
                  "browser_download_url": "https://github.com/org/repo/releases/download/v1.0.5/fikirden-rehberlik-v1.0.5.apk.sha256"
                },
                {
                  "name": "other-tool.sha256",
                  "size": 100,
                  "browser_download_url": "https://github.com/org/repo/releases/download/v1.0.5/other-tool.sha256"
                },
                {
                  "name": "rogue.apk",
                  "size": 100,
                  "browser_download_url": "https://evil.example.com/rogue.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = AppUpdateManager.parseReleaseJson(raw, "org/repo")
        assertNotNull(parsed)
        assertEquals("v1.0.5", parsed!!.tagName)
        assertEquals("fikirden-rehberlik-v1.0.5.apk", parsed.apkFileName)
        assertEquals(12345678L, parsed.apkSizeBytes)
        assertEquals(digestHex, parsed.expectedSha256)
        assertEquals(
            "https://github.com/org/repo/releases/download/v1.0.5/fikirden-rehberlik-v1.0.5.apk.sha256",
            parsed.sha256AssetUrl
        )
        assertFalse(parsed.isDraft)
        assertFalse(parsed.isPrerelease)
    }

    @Test
    fun fcmTokenDocId_isDeterministicAndDoesNotLeakRawToken() {
        val rawToken = "super-secret-fcm-token-value-12345"
        val id1 = FcmTokenManager.buildDocId("uid_abc", rawToken)
        val id2 = FcmTokenManager.buildDocId("uid_abc", rawToken)
        val id3 = FcmTokenManager.buildDocId("uid_abc", "different-token")

        assertEquals(id1, id2)
        assertTrue(id1.startsWith("uid_abc_"))
        assertFalse(id1.contains(rawToken))
        assertFalse(id1 == id3)
    }
}

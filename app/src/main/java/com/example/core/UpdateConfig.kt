package com.example.core

import com.example.BuildConfig

/**
 * Central update configuration for Fikirden Mentör.
 * Repository coordinates are NEVER duplicated across screens or services.
 */
object UpdateConfig {
    /**
     * Optional hardcoded fallback repo in "owner/repo" format.
     * Prefer passing -PgithubReleasesRepo=owner/repo in CI/CD or setting R.string.github_releases_repo.
     */
    const val DEFAULT_GITHUB_REPO: String = ""

    /** Central FCM topic subscribed by devices with update notifications enabled. */
    const val FCM_UPDATES_TOPIC: String = "app_updates"

    /** Intent extra used to open the App Update screen when tapping an update notification. */
    const val EXTRA_OPEN_UPDATES: String = "extra_open_updates"

    /** Intent extra carrying the optional target release tag from the notification payload. */
    const val EXTRA_UPDATE_TAG: String = "extra_update_tag"

    /** Background WorkManager check cadence (6 hours avoids excessive API usage). */
    const val AUTO_CHECK_INTERVAL_HOURS: Long = 6L

    /** Minimum gap between automatic background WorkManager API requests. */
    const val AUTO_CHECK_MIN_GAP_MS: Long = 5L * 60L * 60L * 1000L

    /** Minimum gap between automatic foreground (launch/resume) update checks. */
    const val FOREGROUND_CHECK_MIN_GAP_MS: Long = 5L * 60L * 1000L

    /** Default user-facing copy for update notifications. */
    const val UPDATE_NOTIFICATION_TITLE: String = "Fikirden Mentör güncellendi!"
    const val UPDATE_NOTIFICATION_BODY: String =
        "Yeni bir sürüm yayınlandı. Uygulamanı güncelleyerek yeni özelliklerden ve iyileştirmelerden yararlanabilirsin."

    /** Strictly allowlisted HTTPS hosts for GitHub API and Release APK downloads. */
    val ALLOWED_GITHUB_HOSTS: Set<String> = setOf(
        "github.com",
        "api.github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    val REPO_REGEX: Regex = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

    /** Build-time repo injected by GitHub Actions (-PgithubReleasesRepo=owner/repo). */
    fun buildTimeRepo(): String = BuildConfig.GITHUB_RELEASES_REPO.trim()
}

enum class UpdateSeverity {
    OPTIONAL,
    CRITICAL
}

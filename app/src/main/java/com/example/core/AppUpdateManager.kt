package com.example.core

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.updateDataStore by preferencesDataStore(name = "app_update_prefs")
private val KEY_GITHUB_REPO = stringPreferencesKey("github_repo")
private val KEY_LAST_CHECK_MS = longPreferencesKey("last_check_ms")
private val KEY_LAST_NOTIFIED_TAG = stringPreferencesKey("last_notified_tag")
private val KEY_RATE_LIMIT_RESET_MS = longPreferencesKey("rate_limit_reset_ms")
private val KEY_UPDATE_NOTIFS_ENABLED = booleanPreferencesKey("update_notifications_enabled")
private val KEY_LAST_KNOWN_TAG = stringPreferencesKey("last_known_tag")

private val SEMVER_REGEX = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)$")
private val SHA256_HEX_REGEX = Regex("^[0-9a-fA-F]{64}$")
private const val MAX_RESPONSE_BYTES = 512 * 1024
private const val MAX_APK_BYTES = 250L * 1024L * 1024L // 250 MB safety cap
private const val MAX_REDIRECTS = 5

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val publishedAt: String = "",
    val apkDownloadUrl: String? = null,
    val apkFileName: String? = null,
    val apkSizeBytes: Long = 0L,
    val expectedSha256: String? = null,
    val sha256AssetUrl: String? = null,
    val isDraft: Boolean = false,
    val isPrerelease: Boolean = false
)

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Checking : UpdateCheckResult
    data object RepoNotConfigured : UpdateCheckResult
    data class UpToDate(val currentVersion: String, val checkedAtMillis: Long = System.currentTimeMillis()) : UpdateCheckResult
    data class UpdateAvailable(
        val release: GitHubReleaseInfo,
        val currentVersion: String,
        val severity: UpdateSeverity = UpdateSeverity.OPTIONAL,
        val mandatoryMessage: String = "",
        val checkedAtMillis: Long = System.currentTimeMillis()
    ) : UpdateCheckResult
    data class RateLimited(val resetAtMillis: Long, val message: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : ApkDownloadState
    data object Verifying : ApkDownloadState
    data class Verified(
        val filePath: String,
        val fileName: String,
        val sha256Hex: String,
        val fileSizeBytes: Long,
        val archiveVersionName: String,
        val checksumMatched: Boolean
    ) : ApkDownloadState
    data class Failed(val message: String) : ApkDownloadState
}

enum class ApkInstallLaunchResult {
    LAUNCHED,
    PERMISSION_REQUIRED,
    FAILED
}

/**
 * GitHub Releases OTA update checker, rate-limit handler, secure APK downloader,
 * SHA-256 integrity verifier, and native Android APK installer launcher.
 *
 * Uses REQUEST_INSTALL_PACKAGES + FileProvider scoped strictly to internal cacheDir/updates/
 * to present Android's standard system update confirmation dialog for direct APK updates.
 */
object AppUpdateManager {

    fun currentVersionLabel(): String =
        runCatching { AppVersion.parse("v${BuildConfig.VERSION_NAME}").formatted() }
            .getOrElse { "v${BuildConfig.VERSION_NAME}" }

    fun isValidRepo(raw: String): Boolean = UpdateConfig.REPO_REGEX.matches(raw.trim())

    suspend fun getConfiguredRepo(context: Context): String {
        val stored = context.applicationContext.updateDataStore.data
            .map { prefs -> prefs[KEY_GITHUB_REPO].orEmpty().trim() }
            .first()
        if (isValidRepo(stored)) return stored

        val defaultResRepo = runCatching {
            context.applicationContext.getString(R.string.github_releases_repo).trim()
        }.getOrDefault("")
        if (isValidRepo(defaultResRepo)) return defaultResRepo

        val buildRepo = UpdateConfig.buildTimeRepo()
        if (isValidRepo(buildRepo)) return buildRepo

        return if (isValidRepo(UpdateConfig.DEFAULT_GITHUB_REPO)) UpdateConfig.DEFAULT_GITHUB_REPO else ""
    }

    suspend fun saveConfiguredRepo(context: Context, rawRepo: String): Result<String> {
        val cleaned = rawRepo.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .trimEnd('/')
        if (cleaned.isNotEmpty() && !isValidRepo(cleaned)) {
            return Result.failure(IllegalArgumentException("Geçersiz depo biçimi. Örnek: kullaniciadi/repo-adi"))
        }
        context.applicationContext.updateDataStore.edit { prefs ->
            prefs[KEY_GITHUB_REPO] = cleaned
        }
        return Result.success(cleaned)
    }

    fun observeUpdateNotificationsEnabled(context: Context): Flow<Boolean> =
        context.applicationContext.updateDataStore.data.map { prefs ->
            prefs[KEY_UPDATE_NOTIFS_ENABLED] ?: true
        }

    suspend fun isUpdateNotificationsEnabled(context: Context): Boolean =
        observeUpdateNotificationsEnabled(context).first()

    suspend fun setUpdateNotificationsEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.updateDataStore.edit { prefs ->
            prefs[KEY_UPDATE_NOTIFS_ENABLED] = enabled
        }
    }

    suspend fun getLastCheckMillis(context: Context): Long =
        context.applicationContext.updateDataStore.data
            .map { it[KEY_LAST_CHECK_MS] ?: 0L }
            .first()

    suspend fun getLastNotifiedTag(context: Context): String =
        context.applicationContext.updateDataStore.data
            .map { it[KEY_LAST_NOTIFIED_TAG].orEmpty() }
            .first()

    suspend fun markTagNotified(context: Context, tagName: String) {
        context.applicationContext.updateDataStore.edit { prefs ->
            prefs[KEY_LAST_NOTIFIED_TAG] = tagName.trim()
        }
    }

    suspend fun getRateLimitResetMillis(context: Context): Long =
        context.applicationContext.updateDataStore.data
            .map { it[KEY_RATE_LIMIT_RESET_MS] ?: 0L }
            .first()

    suspend fun shouldSkipAutoCheck(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val rateReset = getRateLimitResetMillis(context)
        if (rateReset > nowMillis) return true
        val lastCheck = getLastCheckMillis(context)
        return lastCheck > 0L && (nowMillis - lastCheck) < UpdateConfig.AUTO_CHECK_MIN_GAP_MS
    }

    suspend fun shouldSkipForegroundAutoCheck(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val rateReset = getRateLimitResetMillis(context)
        if (rateReset > nowMillis) return true
        val lastCheck = getLastCheckMillis(context)
        return lastCheck > 0L && (nowMillis - lastCheck) < UpdateConfig.FOREGROUND_CHECK_MIN_GAP_MS
    }

    /**
     * Evaluates OPTIONAL vs CRITICAL strictly from centralized appConfig.minSupportedVersion.
     * Never infers mandatory status from GitHub Release body text.
     */
    internal fun evaluateSeverity(currentTag: String, minSupportedVersion: String): UpdateSeverity {
        val minClean = minSupportedVersion.trim()
        if (minClean.isBlank()) return UpdateSeverity.OPTIONAL
        return if (isNewerVersion(minClean, currentTag)) UpdateSeverity.CRITICAL else UpdateSeverity.OPTIONAL
    }

    suspend fun checkForUpdate(
        context: Context,
        repoOverride: String? = null,
        minSupportedVersion: String = "",
        mandatoryMessage: String = ""
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val repo = (repoOverride ?: getConfiguredRepo(context)).trim()
        if (repo.isBlank()) return@withContext UpdateCheckResult.RepoNotConfigured
        if (!isValidRepo(repo)) {
            return@withContext UpdateCheckResult.Error("Güncelleme kanalı yapılandırması geçersiz.")
        }

        val nowMs = System.currentTimeMillis()
        val rateReset = getRateLimitResetMillis(context)
        if (rateReset > nowMs) {
            return@withContext UpdateCheckResult.RateLimited(
                resetAtMillis = rateReset,
                message = "Güncelleme sunucusu istek sınırı doldu. Lütfen ${formatClockTime(rateReset)} sonrasında tekrar deneyin."
            )
        }

        val currentLabel = currentVersionLabel()
        val apiUrl = "https://api.github.com/repos/$repo/releases/latest"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "FikirdenMentor-Android")
            }

            val code = connection.responseCode
            val remaining = connection.getHeaderField("X-RateLimit-Remaining")?.toIntOrNull()
            val resetEpochSec = connection.getHeaderField("X-RateLimit-Reset")?.toLongOrNull()

            when (code) {
                HttpURLConnection.HTTP_OK -> {
                    val body = readBounded(connection)
                    val releaseInfo = parseReleaseJson(body, repo)
                        ?: return@withContext UpdateCheckResult.Error("Yayınlanmış kararlı sürüm bilgisi okunamadı.")

                    if (releaseInfo.isDraft || releaseInfo.isPrerelease) {
                        return@withContext UpdateCheckResult.UpToDate(currentLabel, nowMs)
                    }

                    context.applicationContext.updateDataStore.edit { prefs ->
                        prefs[KEY_LAST_CHECK_MS] = nowMs
                        prefs[KEY_LAST_KNOWN_TAG] = releaseInfo.tagName
                        prefs[KEY_RATE_LIMIT_RESET_MS] = 0L
                    }

                    return@withContext if (isNewerVersion(releaseInfo.tagName, currentLabel)) {
                        val severity = evaluateSeverity(currentLabel, minSupportedVersion)
                        UpdateCheckResult.UpdateAvailable(
                            release = releaseInfo,
                            currentVersion = currentLabel,
                            severity = severity,
                            mandatoryMessage = if (severity == UpdateSeverity.CRITICAL) {
                                mandatoryMessage.ifBlank {
                                    "Güvenlik ve uyumluluk için ${releaseInfo.tagName} sürümüne güncelleme gereklidir."
                                }
                            } else "",
                            checkedAtMillis = nowMs
                        )
                    } else {
                        UpdateCheckResult.UpToDate(currentLabel, nowMs)
                    }
                }

                HttpURLConnection.HTTP_NOT_FOUND -> {
                    context.applicationContext.updateDataStore.edit { it[KEY_LAST_CHECK_MS] = nowMs }
                    UpdateCheckResult.Error("Yayınlanmış sürüm bulunamadı veya depo gizli (Private).")
                }

                HttpURLConnection.HTTP_FORBIDDEN, 429 -> {
                    val resetMs = if (resetEpochSec != null && resetEpochSec > 0L) {
                        resetEpochSec * 1000L
                    } else {
                        nowMs + 15L * 60L * 1000L
                    }
                    if (remaining == null || remaining <= 0 || code == 429) {
                        context.applicationContext.updateDataStore.edit {
                            it[KEY_RATE_LIMIT_RESET_MS] = resetMs
                        }
                    }
                    UpdateCheckResult.RateLimited(
                        resetAtMillis = resetMs,
                        message = "Güncelleme sunucusu istek sınırı doldu. Lütfen ${formatClockTime(resetMs)} sonrasında tekrar deneyin."
                    )
                }

                else -> UpdateCheckResult.Error("Güncelleme kontrolü başarısız oldu (HTTP $code).")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            UpdateCheckResult.Error("İnternet bağlantısı veya güncelleme sunucusu kontrol edilemedi.")
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Parses a GitHub Release JSON payload, preferring release APKs and capturing SHA-256 digests.
     */
    internal fun parseReleaseJson(rawJson: String, repo: String): GitHubReleaseInfo? = runCatching {
        val json = JSONObject(rawJson)
        val tagName = json.optString("tag_name").trim()
        if (tagName.isBlank()) return null

        val title = json.optString("name").ifBlank { tagName }
        val notes = json.optString("body").trim()
        val publishedAt = json.optString("published_at").trim()
        val isDraft = json.optBoolean("draft", false)
        val isPrerelease = json.optBoolean("prerelease", false)
        val htmlUrl = json.optString("html_url").takeIf { isSafeGitHubUrl(it, repo) }
            ?: "https://github.com/$repo/releases"

        val assets = json.optJSONArray("assets")
        var apkUrl: String? = null
        var apkName: String? = null
        var apkSize = 0L
        var expectedSha256: String? = null
        var sha256AssetUrl: String? = null

        if (assets != null) {
            val shaCandidates = mutableListOf<Pair<String, String>>()
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name").trim()
                val dlUrl = asset.optString("browser_download_url").trim()
                if (!isSafeGitHubUrl(dlUrl)) continue

                if (name.endsWith(".apk", ignoreCase = true) && isRepoScopedDownloadUrl(dlUrl, repo)) {
                    val preferThis = apkUrl == null || name.contains("release", ignoreCase = true)
                    if (preferThis) {
                        apkUrl = dlUrl
                        apkName = name
                        apkSize = asset.optLong("size", 0L).coerceAtLeast(0L)
                        expectedSha256 = parseDigestSha256(asset.optString("digest"))
                    }
                } else if (name.endsWith(".sha256", ignoreCase = true) ||
                    name.equals("SHA256SUMS.txt", ignoreCase = true)
                ) {
                    if (isRepoScopedDownloadUrl(dlUrl, repo)) {
                        shaCandidates.add(name to dlUrl)
                    }
                }
            }
            if (shaCandidates.isNotEmpty()) {
                sha256AssetUrl = apkName?.let { chosen ->
                    shaCandidates.firstOrNull { it.first.equals("$chosen.sha256", ignoreCase = true) }?.second
                        ?: shaCandidates.firstOrNull { it.first.startsWith(chosen, ignoreCase = true) }?.second
                } ?: shaCandidates.first().second
            }
        }

        GitHubReleaseInfo(
            tagName = tagName,
            title = title,
            releaseNotes = notes,
            htmlUrl = htmlUrl,
            publishedAt = publishedAt,
            apkDownloadUrl = apkUrl,
            apkFileName = apkName,
            apkSizeBytes = apkSize,
            expectedSha256 = expectedSha256,
            sha256AssetUrl = sha256AssetUrl,
            isDraft = isDraft,
            isPrerelease = isPrerelease
        )
    }.getOrNull()

    /**
     * Downloads the APK strictly over HTTPS from the allowlisted GitHub repository into app-specific
     * storage, verifies SHA-256 checksum integrity, and validates APK package name & version.
     * Corrupted or mismatched APKs are immediately deleted.
     */
    suspend fun downloadAndVerifyApk(
        context: Context,
        release: GitHubReleaseInfo,
        expectedRepo: String,
        onState: (ApkDownloadState) -> Unit
    ): ApkDownloadState = withContext(Dispatchers.IO) {
        val downloadUrl = release.apkDownloadUrl
        if (downloadUrl.isNullOrBlank() || !isRepoScopedDownloadUrl(downloadUrl, expectedRepo)) {
            val state = ApkDownloadState.Failed("Güvenli güncelleme indirme bağlantısı bulunamadı.")
            onState(state)
            return@withContext state
        }

        val dir = File(context.applicationContext.cacheDir, "updates")
        if (!dir.exists()) dir.mkdirs()
        // Clean previous cached APK files before downloading the new release
        dir.listFiles()?.forEach { old ->
            if (old.isFile && old.name.endsWith(".apk", ignoreCase = true)) {
                runCatching { old.delete() }
            }
        }

        val safeFileName = (release.apkFileName ?: "fikirden-mentor-${release.tagName}.apk")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
        val targetFile = File(dir, safeFileName)
        val dirCanonical = dir.canonicalPath + File.separator
        if (!targetFile.canonicalPath.startsWith(dirCanonical)) {
            val state = ApkDownloadState.Failed("Güvenli indirme dosya yolu doğrulanamadı.")
            onState(state)
            return@withContext state
        }
        if (targetFile.exists()) targetFile.delete()

        val expectedHash = release.expectedSha256
            ?: release.sha256AssetUrl?.let { fetchExpectedSha256(it, expectedRepo, safeFileName) }

        var conn: HttpURLConnection? = null
        try {
            conn = openValidatedConnection(downloadUrl, expectedRepo)
            val code = conn.responseCode
            if (code !in 200..299) {
                val state = ApkDownloadState.Failed("APK indirilemedi (HTTP $code).")
                onState(state)
                return@withContext state
            }

            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            if (totalBytes > MAX_APK_BYTES) {
                val state = ApkDownloadState.Failed("APK dosya boyutu güvenlik sınırını aşıyor.")
                onState(state)
                return@withContext state
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastEmitMs = 0L

            conn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read == -1) break
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) {
                            throw SecurityException("APK boyutu sınırı aşıldı.")
                        }
                        output.write(buf, 0, read)
                        digest.update(buf, 0, read)

                        val now = System.currentTimeMillis()
                        if (now - lastEmitMs > 120L || (totalBytes > 0L && downloaded == totalBytes)) {
                            lastEmitMs = now
                            val frac = if (totalBytes > 0L) (downloaded.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
                            onState(ApkDownloadState.Downloading(frac, downloaded, totalBytes))
                        }
                    }
                    output.flush()
                }
            }

            onState(ApkDownloadState.Verifying)
            val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }

            val checksumMatched = if (!expectedHash.isNullOrBlank()) {
                val match = actualSha256.equals(expectedHash.trim(), ignoreCase = true)
                if (!match) {
                    targetFile.delete()
                    val state = ApkDownloadState.Failed(
                        "SHA-256 bütünlük doğrulaması başarısız oldu. Bozuk veya değiştirilmiş dosya silindi."
                    )
                    onState(state)
                    return@withContext state
                }
                true
            } else {
                false
            }

            // Verify APK archive package identity & version before marking verified
            val archiveInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageArchiveInfo(
                        targetFile.absolutePath,
                        PackageManager.PackageInfoFlags.of(0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageArchiveInfo(targetFile.absolutePath, 0)
                }
            }.getOrNull()

            if (archiveInfo == null) {
                targetFile.delete()
                val state = ApkDownloadState.Failed("İndirilen dosya geçerli bir Android APK paketi değil.")
                onState(state)
                return@withContext state
            }

            if (archiveInfo.packageName != context.packageName) {
                targetFile.delete()
                val state = ApkDownloadState.Failed(
                    "Paket adı eşleşmedi (${archiveInfo.packageName}). Güvenlik nedeniyle dosya silindi."
                )
                onState(state)
                return@withContext state
            }

            val archiveVerRaw = archiveInfo.versionName.orEmpty().ifBlank { release.tagName }
            val archiveVer = if (archiveVerRaw.startsWith("v", ignoreCase = true)) {
                archiveVerRaw
            } else {
                "v$archiveVerRaw"
            }
            if (isKnownSemver(archiveVer) && isNewerVersion(currentVersionLabel(), archiveVer)) {
                targetFile.delete()
                val state = ApkDownloadState.Failed(
                    "İndirilen APK sürümü ($archiveVer) mevcut sürümden eski. Dosya silindi."
                )
                onState(state)
                return@withContext state
            }

            val verified = ApkDownloadState.Verified(
                filePath = targetFile.absolutePath,
                fileName = safeFileName,
                sha256Hex = actualSha256,
                fileSizeBytes = downloaded,
                archiveVersionName = archiveVer,
                checksumMatched = checksumMatched
            )
            onState(verified)
            verified
        } catch (e: CancellationException) {
            targetFile.delete()
            throw e
        } catch (e: Exception) {
            targetFile.delete()
            val state = ApkDownloadState.Failed(
                e.message?.take(160) ?: "APK indirme veya doğrulama sırasında hata oluştu."
            )
            onState(state)
            state
        } finally {
            conn?.disconnect()
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }

    fun openInstallPermissionSettings(context: Context): Result<Unit> = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Launches Android's native system package installer dialog ("Bu uygulamayı güncellemek istiyor musunuz? -> Güncelle")
     * strictly for a verified APK residing inside internal cacheDir/updates/.
     */
    fun launchApkInstaller(context: Context, apkFilePath: String): Pair<ApkInstallLaunchResult, String?> {
        val updatesDir = File(context.applicationContext.cacheDir, "updates")
        val apkFile = File(apkFilePath)
        val validLocation = runCatching {
            apkFile.exists() &&
                apkFile.isFile &&
                apkFile.name.endsWith(".apk", ignoreCase = true) &&
                apkFile.canonicalPath.startsWith(updatesDir.canonicalPath + File.separator)
        }.getOrDefault(false)

        if (!validLocation) {
            return ApkInstallLaunchResult.FAILED to "Güncelleme dosyası bulunamadı. Lütfen yeniden indirin."
        }

        if (!canInstallPackages(context)) {
            openInstallPermissionSettings(context)
            return ApkInstallLaunchResult.PERMISSION_REQUIRED to
                "Kurulum için 'Bu kaynaktan izin ver' ayarını açın; geri döndüğünüzde güncelleme otomatik başlayacak."
        }

        return try {
            val uri = FileProvider.getUriForFile(
                context.applicationContext,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ApkInstallLaunchResult.LAUNCHED to null
        } catch (_: Exception) {
            ApkInstallLaunchResult.FAILED to "Kurulum ekranı açılamadı. Lütfen Sürüm Sayfası üzerinden indirin."
        }
    }

    /**
     * Fallback zero-permission browser opener for the official release page.
     */
    fun openInBrowser(context: Context, url: String, expectedRepo: String = ""): Result<Unit> = try {
        if (!isSafeGitHubUrl(url, expectedRepo)) {
            Result.failure(IllegalArgumentException("Geçersiz veya güvenilmeyen bağlantı adresi."))
        } else {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun openValidatedConnection(initialUrl: String, expectedRepo: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) {
            if (!isSafeGitHubUrl(currentUrl, if (currentUrl.contains("github.com/")) expectedRepo else "")) {
                throw SecurityException("Güvenilmeyen yönlendirme adresi engellendi.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 20_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "FikirdenMentor-Android")
            }
            val code = conn.responseCode
            if (code in 301..308) {
                val location = conn.getHeaderField("Location").orEmpty()
                conn.disconnect()
                if (location.isBlank() || !isSafeGitHubUrl(location)) {
                    throw SecurityException("Geçersiz HTTPS yönlendirmesi.")
                }
                currentUrl = location
            } else {
                return conn
            }
        }
        throw SecurityException("Çok fazla yönlendirme algılandı.")
    }

    private fun fetchExpectedSha256(url: String, expectedRepo: String, apkFileName: String): String? = runCatching {
        val conn = openValidatedConnection(url, expectedRepo)
        try {
            if (conn.responseCode !in 200..299) return null
            val text = readBounded(conn)
            parseSha256FileContent(text, apkFileName)
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    internal fun parseDigestSha256(rawDigest: String?): String? {
        if (rawDigest.isNullOrBlank()) return null
        val cleaned = rawDigest.trim().removePrefix("sha256:").removePrefix("SHA256:").trim()
        return cleaned.takeIf { SHA256_HEX_REGEX.matches(it) }?.lowercase()
    }

    internal fun parseSha256FileContent(content: String, expectedFileName: String): String? {
        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null
        for (line in lines) {
            val parts = line.split(Regex("\\s+"))
            val candidate = parts.firstOrNull().orEmpty()
            if (SHA256_HEX_REGEX.matches(candidate)) {
                if (parts.size == 1 || parts.drop(1).any { it.contains(expectedFileName, ignoreCase = true) }) {
                    return candidate.lowercase()
                }
            }
        }
        // Only allow unmatched fallback when the checksum file contains a single hash entry.
        if (lines.size == 1) {
            val firstToken = lines.first().split(Regex("\\s+")).firstOrNull().orEmpty()
            return firstToken.takeIf { SHA256_HEX_REGEX.matches(it) }?.lowercase()
        }
        return null
    }

    internal fun verifyBytesSha256(bytes: ByteArray, expectedSha256Hex: String): Boolean {
        val actual = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        return actual.equals(expectedSha256Hex.trim(), ignoreCase = true)
    }

    internal fun isKnownSemver(tag: String): Boolean {
        val clean = tag.trim()
        if (clean.isBlank()) return false
        return runCatching { AppVersion.parse(clean) }.isSuccess || parseNumericTriple(clean) != null
    }

    internal fun isNewerVersion(remoteTag: String, currentTag: String): Boolean {
        val remoteCustom = runCatching { AppVersion.parse(remoteTag) }.getOrNull()
        val currentCustom = runCatching { AppVersion.parse(currentTag) }.getOrNull()
        if (remoteCustom != null && currentCustom != null) {
            return remoteCustom > currentCustom
        }
        val remoteParts = parseNumericTriple(remoteTag) ?: return false
        val currentParts = parseNumericTriple(currentTag) ?: return false
        for (i in 0..2) {
            if (remoteParts[i] != currentParts[i]) return remoteParts[i] > currentParts[i]
        }
        return false
    }

    internal fun isSafeGitHubUrl(raw: String, expectedRepo: String = ""): Boolean {
        return try {
            val uri = Uri.parse(raw)
            val host = uri.host?.lowercase() ?: return false
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            if (host !in UpdateConfig.ALLOWED_GITHUB_HOSTS) return false
            if (expectedRepo.isNotBlank() && host == "github.com") {
                val path = uri.path.orEmpty()
                return path.startsWith("/$expectedRepo/", ignoreCase = true) ||
                    path.equals("/$expectedRepo", ignoreCase = true)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    internal fun isRepoScopedDownloadUrl(raw: String, expectedRepo: String): Boolean {
        if (!isSafeGitHubUrl(raw)) return false
        return try {
            val uri = Uri.parse(raw)
            val host = uri.host?.lowercase() ?: return false
            when (host) {
                "github.com" -> expectedRepo.isBlank() ||
                    uri.path.orEmpty().startsWith("/$expectedRepo/releases/download/", ignoreCase = true)
                "api.github.com" -> expectedRepo.isBlank() ||
                    uri.path.orEmpty().startsWith("/repos/$expectedRepo/releases/assets/", ignoreCase = true)
                "objects.githubusercontent.com",
                "release-assets.githubusercontent.com" -> true
                else -> false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format(Locale.forLanguageTag("tr-TR"), "%.1f MB", mb)
        else String.format(Locale.forLanguageTag("tr-TR"), "%.0f KB", bytes / 1024.0)
    }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return "Henüz kontrol edilmedi"
        val fmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("tr-TR"))
        return fmt.format(Date(millis))
    }

    private fun formatClockTime(millis: Long): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR"))
        return fmt.format(Date(millis))
    }

    private fun parseNumericTriple(raw: String): List<Int>? {
        val match = SEMVER_REGEX.matchEntire(raw.trim()) ?: return null
        return listOf(
            match.groupValues[1].toIntOrNull() ?: return null,
            match.groupValues[2].toIntOrNull() ?: return null,
            match.groupValues[3].toIntOrNull() ?: return null
        )
    }

    private fun readBounded(connection: HttpURLConnection): String {
        connection.inputStream.use { input ->
            val buf = ByteArray(8 * 1024)
            val out = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                total += read
                if (total > MAX_RESPONSE_BYTES) break
                out.write(buf, 0, read)
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }
}

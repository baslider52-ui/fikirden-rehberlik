package com.example.core

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

private val Context.updateDataStore by preferencesDataStore(name = "app_update_prefs")
private val KEY_GITHUB_REPO = stringPreferencesKey("github_repo")

private val REPO_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
private val SEMVER_REGEX = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)$")
private const val MAX_RESPONSE_BYTES = 256 * 1024
private val ALLOWED_DOWNLOAD_HOSTS = setOf(
    "github.com",
    "objects.githubusercontent.com",
    "release-assets.githubusercontent.com"
)

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?
)

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Checking : UpdateCheckResult
    data object RepoNotConfigured : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class UpdateAvailable(val release: GitHubReleaseInfo, val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdateManager {

    fun currentVersionLabel(): String =
        runCatching { AppVersion.parse("v${BuildConfig.VERSION_NAME}").formatted() }
            .getOrElse { "v${BuildConfig.VERSION_NAME}" }

    fun isValidRepo(raw: String): Boolean = REPO_REGEX.matches(raw.trim())

    suspend fun getConfiguredRepo(context: Context): String {
        val stored = context.applicationContext.updateDataStore.data
            .map { prefs -> prefs[KEY_GITHUB_REPO].orEmpty().trim() }
            .first()
        if (isValidRepo(stored)) return stored

        val defaultRepo = runCatching {
            context.applicationContext.getString(R.string.github_releases_repo).trim()
        }.getOrDefault("")
        if (isValidRepo(defaultRepo)) return defaultRepo

        val buildRepo = BuildConfig.GITHUB_RELEASES_REPO.trim()
        return if (isValidRepo(buildRepo)) buildRepo else ""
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

    suspend fun checkForUpdate(context: Context, repoOverride: String? = null): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            val repo = (repoOverride ?: getConfiguredRepo(context)).trim()
            if (repo.isBlank()) return@withContext UpdateCheckResult.RepoNotConfigured
            if (!isValidRepo(repo)) {
                return@withContext UpdateCheckResult.Error("Geçersiz GitHub depo adı. Örnek: kullaniciadi/repo-adi")
            }

            val currentLabel = currentVersionLabel()
            val apiUrl = "https://api.github.com/repos/$repo/releases/latest"
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "FikirdenRehberlik-Android")
                }

                val code = connection.responseCode
                when (code) {
                    HttpURLConnection.HTTP_OK -> {
                        val body = readBounded(connection)
                        val json = JSONObject(body)
                        val tagName = json.optString("tag_name").trim()
                        if (tagName.isBlank()) {
                            return@withContext UpdateCheckResult.Error("Sürüm etiketi bulunamadı.")
                        }
                        val title = json.optString("name").ifBlank { tagName }
                        val notes = json.optString("body").trim()
                        val htmlUrl = json.optString("html_url").takeIf { isSafeGitHubUrl(it) }
                            ?: "https://github.com/$repo/releases"

                        val assets = json.optJSONArray("assets")
                        var apkUrl: String? = null
                        var apkName: String? = null
                        if (assets != null) {
                            for (i in 0 until assets.length()) {
                                val asset = assets.optJSONObject(i) ?: continue
                                val name = asset.optString("name")
                                val dlUrl = asset.optString("browser_download_url")
                                if (name.endsWith(".apk", ignoreCase = true) && isSafeGitHubUrl(dlUrl)) {
                                    apkUrl = dlUrl
                                    apkName = name
                                    // Prefer release APK over debug APK if both exist
                                    if (name.contains("release", ignoreCase = true)) break
                                }
                            }
                        }

                        val releaseInfo = GitHubReleaseInfo(
                            tagName = tagName,
                            title = title,
                            releaseNotes = notes,
                            htmlUrl = htmlUrl,
                            apkDownloadUrl = apkUrl,
                            apkFileName = apkName
                        )

                        return@withContext if (isNewerVersion(tagName, currentLabel)) {
                            UpdateCheckResult.UpdateAvailable(releaseInfo, currentLabel)
                        } else {
                            UpdateCheckResult.UpToDate(currentLabel)
                        }
                    }
                    HttpURLConnection.HTTP_NOT_FOUND ->
                        UpdateCheckResult.Error("Yayınlanmış sürüm bulunamadı veya depo gizli (Private). Public bir Release deposu kullanın.")
                    HttpURLConnection.HTTP_FORBIDDEN ->
                        UpdateCheckResult.Error("GitHub istek sınırı doldu. Lütfen biraz sonra tekrar deneyin.")
                    else ->
                        UpdateCheckResult.Error("Güncelleme kontrolü başarısız oldu (HTTP $code).")
                }
            } catch (_: Exception) {
                UpdateCheckResult.Error("İnternet bağlantısı veya GitHub erişimi kontrol edilemedi.")
            } finally {
                connection?.disconnect()
            }
        }

    fun startDownload(context: Context, release: GitHubReleaseInfo): Result<String> {
        val downloadUrl = release.apkDownloadUrl
        if (downloadUrl.isNullOrBlank() || !isSafeGitHubUrl(downloadUrl)) {
            return openInBrowser(context, release.htmlUrl).map {
                "APK dosyası doğrudan bulunamadığı için sürüm sayfası tarayıcıda açıldı."
            }
        }

        return try {
            val safeFileName = (release.apkFileName ?: "fikirden-rehberlik-${release.tagName}.apk")
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(downloadUrl))
                .setTitle("Fikirden Rehberlik ${release.tagName}")
                .setDescription("Yeni sürüm indiriliyor. Tamamlandığında bildirime dokunarak kurabilirsiniz.")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeFileName)
                .setMimeType("application/vnd.android.package-archive")
            dm.enqueue(request)
            Result.success("İndirme başlatıldı: $safeFileName. Tamamlanınca üst bildirimden kurabilirsiniz.")
        } catch (_: Exception) {
            openInBrowser(context, downloadUrl).map {
                "İndirme tarayıcıda başlatıldı."
            }
        }
    }

    fun openInBrowser(context: Context, url: String): Result<Unit> = try {
        if (!isSafeGitHubUrl(url)) {
            Result.failure(IllegalArgumentException("Geçersiz bağlantı adresi."))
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

    private fun parseNumericTriple(raw: String): List<Int>? {
        val match = SEMVER_REGEX.matchEntire(raw.trim()) ?: return null
        return listOf(
            match.groupValues[1].toIntOrNull() ?: return null,
            match.groupValues[2].toIntOrNull() ?: return null,
            match.groupValues[3].toIntOrNull() ?: return null
        )
    }

    private fun isSafeGitHubUrl(raw: String): Boolean {
        return try {
            val uri = Uri.parse(raw)
            uri.scheme.equals("https", ignoreCase = true) &&
                uri.host?.lowercase() in ALLOWED_DOWNLOAD_HOSTS
        } catch (_: Exception) {
            false
        }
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

package com.example.core

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager check against GitHub Releases.
 * Skips requests when recently checked or rate-limited, respects user notification preference,
 * and avoids sending duplicate notifications for the same release tag.
 */
class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            if (!AppUpdateManager.isUpdateNotificationsEnabled(applicationContext)) {
                return Result.success()
            }
            if (AppUpdateManager.shouldSkipAutoCheck(applicationContext)) {
                return Result.success()
            }
            val repo = AppUpdateManager.getConfiguredRepo(applicationContext)
            if (repo.isBlank()) return Result.success()

            val result = AppUpdateManager.checkForUpdate(applicationContext, repoOverride = repo)
            if (result is UpdateCheckResult.UpdateAvailable) {
                val tag = result.release.tagName
                val lastNotified = AppUpdateManager.getLastNotifiedTag(applicationContext)
                if (!lastNotified.equals(tag, ignoreCase = true) &&
                    AppNotificationHelper.hasPermission(applicationContext)
                ) {
                    AppNotificationHelper.showUpdateNotification(
                        context = applicationContext,
                        tagName = tag
                    )
                    AppUpdateManager.markTagNotified(applicationContext, tag)
                }
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success() // Never crash or aggressively retry on offline/API errors
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "fikirden_update_check"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(
                UpdateConfig.AUTO_CHECK_INTERVAL_HOURS,
                TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

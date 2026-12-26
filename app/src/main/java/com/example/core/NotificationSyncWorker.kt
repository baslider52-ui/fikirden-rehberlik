package com.example.core

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.model.AppNotification
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Zero-setup, server-free background notification sync powered by WorkManager.
 * Complements the real-time foreground Firestore listener while the app is closed/backgrounded.
 * Note: Android enforces a 15-minute minimum interval for periodic background work.
 */
class NotificationSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            if (FirebaseApp.getApps(applicationContext).isEmpty()) {
                FirebaseApp.initializeApp(applicationContext)
            }
            val uid = Firebase.auth.currentUser?.uid ?: return Result.success()
            if (!AppNotificationHelper.hasPermission(applicationContext)) return Result.success()

            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)

            val snap = db.collection("users")
                .document(uid)
                .collection("notifications")
                .whereEqualTo("read", false)
                .limit(20)
                .get()
                .await()

            val unread = snap.toObjects(
                AppNotification::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.createdAt?.toDate()?.time ?: 0L }

            if (unread.isEmpty()) return Result.success()

            if (!AppNotificationHelper.isPrimed(applicationContext, uid)) {
                AppNotificationHelper.markSeen(applicationContext, uid, unread.map { it.id }, markPrimed = true)
                return Result.success()
            }

            val seen = AppNotificationHelper.getSeenIds(applicationContext, uid)
            val fresh = unread.filter { it.id.isNotBlank() && it.id !in seen }
            if (fresh.isNotEmpty()) {
                fresh.take(5).forEach { notif ->
                    AppNotificationHelper.showNotification(
                        context = applicationContext,
                        idSeed = notif.id,
                        title = notif.title,
                        body = notif.body
                    )
                }
                AppNotificationHelper.markSeen(applicationContext, uid, fresh.map { it.id }, markPrimed = true)
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "fikirden_notification_sync"
        private const val SYNC_INTERVAL_MINUTES = 15L

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<NotificationSyncWorker>(
                SYNC_INTERVAL_MINUTES,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}

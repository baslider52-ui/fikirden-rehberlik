package com.example.core

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

/**
 * Manages Android FCM tokens in Firestore `deviceTokens/{uid}_{hash}` and the `app_updates` topic.
 * Never logs raw FCM tokens or credentials.
 */
object FcmTokenManager {
    private const val TAG = "FcmTokenManager"
    private const val COLLECTION_DEVICE_TOKENS = "deviceTokens"

    private fun getDb(context: Context): FirebaseFirestore {
        val dbId = context.getString(R.string.firestore_database_id)
        return FirebaseFirestore.getInstance(dbId)
    }

    internal fun buildDocId(uid: String, token: String): String {
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(token.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(32)
        val safeUid = uid.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)
        return "${safeUid}_$hash"
    }

    @Suppress("DEPRECATION")
    suspend fun syncCurrentToken(context: Context) {
        val uid = Firebase.auth.currentUser?.uid ?: return
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isNotBlank()) {
                saveTokenForUser(context, uid, token)
            }
            val updatesEnabled = AppUpdateManager.isUpdateNotificationsEnabled(context)
            syncUpdatesTopic(updatesEnabled)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "FCM token sync skipped: ${e.javaClass.simpleName}")
        }
    }

    suspend fun syncUpdatesTopic(enabled: Boolean) {
        try {
            val messaging = FirebaseMessaging.getInstance()
            if (enabled) {
                messaging.subscribeToTopic(UpdateConfig.FCM_UPDATES_TOPIC).await()
            } else {
                messaging.unsubscribeFromTopic(UpdateConfig.FCM_UPDATES_TOPIC).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "FCM topic sync skipped: ${e.javaClass.simpleName}")
        }
    }

    suspend fun saveTokenForUser(context: Context, uid: String, token: String) {
        if (uid.isBlank() || token.isBlank()) return
        try {
            val docId = buildDocId(uid, token)
            val updatesEnabled = AppUpdateManager.isUpdateNotificationsEnabled(context)
            val data = mapOf(
                "userId" to uid,
                "token" to token,
                "platform" to "android",
                "active" to true,
                "updateNotificationsEnabled" to updatesEnabled,
                "appPackage" to context.packageName,
                "appVersion" to BuildConfig.VERSION_NAME,
                "deviceModel" to "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            getDb(context)
                .collection(COLLECTION_DEVICE_TOKENS)
                .document(docId)
                .set(data, SetOptions.merge())
                .await()
            Log.d(TAG, "Device token synced")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Device token save failed: ${e.javaClass.simpleName}")
        }
    }

    @Suppress("DEPRECATION")
    suspend fun unregisterCurrentToken(context: Context) {
        val uid = Firebase.auth.currentUser?.uid ?: return
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isBlank()) return
            val docId = buildDocId(uid, token)
            getDb(context)
                .collection(COLLECTION_DEVICE_TOKENS)
                .document(docId)
                .delete()
                .await()
            Log.d(TAG, "Device token removed on sign-out")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Device token cleanup skipped: ${e.javaClass.simpleName}")
        }
    }
}

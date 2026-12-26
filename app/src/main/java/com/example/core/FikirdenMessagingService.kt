package com.example.core

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Receives FCM push notifications (including release updates) and handles token rotation.
 * Respects the user's update notification preference and prevents duplicate or stale alerts.
 */
class FikirdenMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = Firebase.auth.currentUser?.uid ?: return
        serviceScope.launch {
            FcmTokenManager.saveTokenForUser(applicationContext, uid, token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val isAppUpdate = data["type"] == "APP_UPDATE" || data["action"] == "open_updates"
        val tag = data["tag"].orEmpty().trim()
        val title = message.notification?.title
            ?: data["title"]
            ?: if (isAppUpdate) UpdateConfig.UPDATE_NOTIFICATION_TITLE else "Fikirden Rehberlik"
        val body = message.notification?.body
            ?: data["body"]
            ?: if (isAppUpdate) UpdateConfig.UPDATE_NOTIFICATION_BODY else return

        if (isAppUpdate) {
            // Execute synchronously on FCM's background worker thread so OS won't kill the job before completion.
            runBlocking(Dispatchers.IO) {
                if (!AppUpdateManager.isUpdateNotificationsEnabled(applicationContext)) return@runBlocking
                if (tag.isNotBlank()) {
                    if (AppUpdateManager.isKnownSemver(tag) &&
                        !AppUpdateManager.isNewerVersion(tag, AppUpdateManager.currentVersionLabel())
                    ) {
                        return@runBlocking
                    }
                    val lastTag = AppUpdateManager.getLastNotifiedTag(applicationContext)
                    if (lastTag.equals(tag, ignoreCase = true)) return@runBlocking
                    AppUpdateManager.markTagNotified(applicationContext, tag)
                }
                AppNotificationHelper.showUpdateNotification(
                    context = applicationContext,
                    tagName = tag.ifBlank { "latest" },
                    title = title,
                    body = body
                )
            }
        } else {
            val idSeed = data["notificationId"]
                ?.takeIf { it.isNotBlank() }
                ?: message.messageId
                ?: "${title}_${body}".hashCode().toString()
            AppNotificationHelper.showNotification(
                context = applicationContext,
                idSeed = idSeed,
                title = title,
                body = body
            )
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}

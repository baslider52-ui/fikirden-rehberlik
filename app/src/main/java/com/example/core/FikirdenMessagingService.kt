package com.example.core

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives FCM push notifications (including release updates) and handles token rotation.
 * Respects the user's update notification preference and prevents duplicate alerts per version tag.
 */
class FikirdenMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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
            serviceScope.launch {
                if (!AppUpdateManager.isUpdateNotificationsEnabled(applicationContext)) return@launch
                if (tag.isNotBlank()) {
                    val lastTag = AppUpdateManager.getLastNotifiedTag(applicationContext)
                    if (lastTag.equals(tag, ignoreCase = true)) return@launch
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
}

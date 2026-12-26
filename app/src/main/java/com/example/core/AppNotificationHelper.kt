package com.example.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object AppNotificationHelper {
    const val CHANNEL_ID = "fikirden_updates"
    private const val CHANNEL_NAME = "Anlık Bildirimler"
    private const val CHANNEL_DESC = "Deneme sonuçları, sınıf ve görev bildirimleri"
    private const val PREFS_NAME = "fikirden_notification_state"
    private const val MAX_SEEN_IDS = 200

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isPrimed(context: Context, userId: String): Boolean {
        if (userId.isBlank()) return false
        return prefs(context).getBoolean("primed_$userId", false)
    }

    fun getSeenIds(context: Context, userId: String): Set<String> {
        if (userId.isBlank()) return emptySet()
        return prefs(context).getStringSet("seen_$userId", emptySet())?.toSet() ?: emptySet()
    }

    fun markSeen(context: Context, userId: String, ids: Collection<String>, markPrimed: Boolean = true) {
        if (userId.isBlank()) return
        val sp = prefs(context)
        val merged = LinkedHashSet<String>()
        sp.getStringSet("seen_$userId", emptySet())?.let { merged.addAll(it) }
        ids.filter { it.isNotBlank() }.forEach { merged.add(it) }
        val trimmed = if (merged.size > MAX_SEEN_IDS) {
            merged.toList().takeLast(MAX_SEEN_IDS).toSet()
        } else {
            merged
        }
        val editor = sp.edit().putStringSet("seen_$userId", trimmed)
        if (markPrimed) editor.putBoolean("primed_$userId", true)
        editor.apply()
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESC
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        idSeed: String,
        title: String,
        body: String,
        openUpdates: Boolean = false,
        updateTag: String = ""
    ) {
        if (!hasPermission(context)) return
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openUpdates) {
                putExtra(UpdateConfig.EXTRA_OPEN_UPDATES, true)
                if (updateTag.isNotBlank()) {
                    putExtra(UpdateConfig.EXTRA_UPDATE_TAG, updateTag)
                }
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            idSeed.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "Fikirden Rehberlik" })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(idSeed.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and notify
        }
    }

    fun showUpdateNotification(
        context: Context,
        tagName: String,
        title: String = UpdateConfig.UPDATE_NOTIFICATION_TITLE,
        body: String = UpdateConfig.UPDATE_NOTIFICATION_BODY
    ) {
        showNotification(
            context = context,
            idSeed = "app_update_$tagName",
            title = title,
            body = body,
            openUpdates = true,
            updateTag = tagName
        )
    }
}

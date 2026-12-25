package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object LocalNotificationHelper {
    private const val CHANNEL_ID = "sonora_admin_messages"
    private const val CHANNEL_NAME = "Sonora Bildirimleri"
    private const val CHANNEL_DESC = "Yönetici duyuruları, önemli mesajlar ve resimli bildirimler."
    private const val PREFS_NAME = "sonora_seen_notifications"
    private const val KEY_SEEN_IDS = "seen_ids_set"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun showSystemNotification(context: Context, notification: AdminNotification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notification.id.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val bitmap: Bitmap? = if (notification.imageBase64.isNotBlank()) {
            ImageAutoEnhancer.decodeDataUri(notification.imageBase64)
        } else null

        val priority = when (notification.priority) {
            "CRITICAL" -> NotificationCompat.PRIORITY_MAX
            "HIGH" -> NotificationCompat.PRIORITY_HIGH
            else -> NotificationCompat.PRIORITY_DEFAULT
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(notification.title)
            .setContentText(notification.body)
            .setAutoCancel(true)
            .setPriority(priority)
            .setContentIntent(pendingIntent)

        when {
            bitmap != null && (notification.type == "BIG" || notification.type == "POPUP") -> {
                builder.setLargeIcon(bitmap)
                builder.setStyle(
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(bitmap)
                        .bigLargeIcon(null as Bitmap?)
                        .setBigContentTitle(notification.title)
                        .setSummaryText(notification.body)
                )
            }
            notification.type == "BIG" || notification.body.length > 55 -> {
                builder.setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(notification.body)
                        .setBigContentTitle(notification.title)
                )
            }
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notification.id.hashCode(), builder.build())
        }
    }

    fun getSeenIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_SEEN_IDS, emptySet()).orEmpty().toSet()
    }

    fun markSeen(context: Context, id: String) {
        if (id.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val next = prefs.getStringSet(KEY_SEEN_IDS, emptySet()).orEmpty().toMutableSet()
        next.add(id)
        prefs.edit().putStringSet(KEY_SEEN_IDS, next.take(300).toSet()).apply()
    }
}

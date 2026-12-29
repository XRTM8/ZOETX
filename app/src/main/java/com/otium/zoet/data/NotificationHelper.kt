package com.otium.zoet.data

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
import com.otium.zoet.MainActivity
import com.otium.zoet.R

object NotificationHelper {
    const val CHANNEL_EPISODES = "new_episodes"
    const val CHANNEL_UPDATES = "app_updates"
    const val EXTRA_ITEM_URL = "zoet_item_url"
    private const val GROUP_EPISODES = "zoet_episodes_group"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val app = context.applicationContext
        runCatching {
            val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_EPISODES,
                    "حلقات جديدة",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "تنبيه عند صدور حلقات جديدة لمسلسلاتك المفضلة"
                }
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_UPDATES,
                    "تحديثات التطبيق",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "تنبيه عند توفر إصدار جديد من ZOET"
                    setSound(null, null)
                    enableVibration(false)
                }
            )
        }
    }

    fun hasPermission(context: Context): Boolean {
        val app = context.applicationContext
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                app,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && runCatching {
            NotificationManagerCompat.from(app).areNotificationsEnabled()
        }.getOrDefault(false)
    }

    fun showNewEpisode(
        context: Context,
        seriesTitle: String,
        episodeNumber: Int,
        notificationId: Int,
        itemUrl: String = ""
    ) {
        val cleanTitle = seriesTitle.trim()
        if (cleanTitle.isEmpty() || episodeNumber <= 0) return
        val app = context.applicationContext
        if (!hasPermission(app)) return
        ensureChannels(app)
        val safeId = notificationId and 0x7FFFFFFF
        val intent = Intent(app, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (itemUrl.isNotBlank()) putExtra(EXTRA_ITEM_URL, itemUrl)
        }
        val pi = PendingIntent.getActivity(
            app,
            safeId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(app, CHANNEL_EPISODES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("حلقة جديدة متوفرة")
            .setContentText("توفرت الحلقة $episodeNumber من $cleanTitle")
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setGroup(GROUP_EPISODES)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(app).notify(safeId, notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and notify.
        } catch (_: Throwable) {
            // Keep background worker resilient.
        }
    }
}

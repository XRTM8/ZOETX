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

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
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
                description = "تنبيه عند توفر إصدار جديد من ZOETX"
            }
        )
    }

    fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showNewEpisode(context: Context, seriesTitle: String, episodeNumber: Int, notificationId: Int) {
        if (!hasPermission(context)) return
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_EPISODES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("حلقة جديدة متوفرة")
            .setContentText("توفرت الحلقة $episodeNumber من $seriesTitle")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}

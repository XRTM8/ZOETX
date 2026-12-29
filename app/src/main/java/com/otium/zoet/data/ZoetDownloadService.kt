package com.otium.zoet.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Scheduler
import com.otium.zoet.MainActivity
import com.otium.zoet.R

@OptIn(UnstableApi::class)
class ZoetDownloadService : DownloadService(
    FOREGROUND_NOTIFICATION_ID,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    OfflineDownloads.CHANNEL_DOWNLOADS,
    R.string.app_name,
    0
) {
    override fun onCreate() {
        ensureDownloadChannel(this)
        super.onCreate()
    }

    override fun getDownloadManager(): DownloadManager = OfflineDownloads.getDownloadManager(this)

    override fun getScheduler(): Scheduler? = null

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int
    ): Notification {
        ensureDownloadChannel(this)
        val downloading = downloads.filter { it.state == Download.STATE_DOWNLOADING }
        val activeCount = downloads.count {
            it.state == Download.STATE_DOWNLOADING || it.state == Download.STATE_QUEUED
        }
        val validPercents = downloading
            .map { it.percentDownloaded }
            .filter { it >= 0f && it.isFinite() }
        val avgPct = if (validPercents.isNotEmpty()) {
            validPercents.average().toInt().coerceIn(0, 100)
        } else null

        val contentText = when {
            notMetRequirements != 0 && activeCount > 0 -> "بانتظار توفر الاتصال ($activeCount)"
            activeCount == 0 -> "التنزيلات مكتملة"
            avgPct != null -> "جاري تنزيل $activeCount عنصر ($avgPct%)"
            else -> "جاري تجهيز التنزيل ($activeCount)"
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            FOREGROUND_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, OfflineDownloads.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("تنزيلات ZOET")
            .setContentText(contentText)
            .setContentIntent(pi)
            .setOngoing(activeCount > 0)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setProgress(100, avgPct ?: 0, activeCount > 0 && avgPct == null)
            .build()
    }

    private fun ensureDownloadChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            nm.createNotificationChannel(
                NotificationChannel(
                    OfflineDownloads.CHANNEL_DOWNLOADS,
                    "التنزيلات",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "حالة تنزيل الحلقات للمشاهدة بدون إنترنت"
                    setSound(null, null)
                    enableVibration(false)
                }
            )
        }
    }

    companion object {
        private const val FOREGROUND_NOTIFICATION_ID = 4201
    }
}

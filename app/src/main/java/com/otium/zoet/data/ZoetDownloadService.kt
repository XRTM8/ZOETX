package com.otium.zoet.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Scheduler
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
        val active = downloads.count { it.state == Download.STATE_DOWNLOADING || it.state == Download.STATE_QUEUED }
        val pct = downloads.firstOrNull { it.state == Download.STATE_DOWNLOADING }
            ?.percentDownloaded
            ?.takeIf { it >= 0f }
            ?.toInt()
        val text = if (pct != null) {
            "جاري تنزيل $active حلقة ($pct%)"
        } else {
            "جاري تنزيل $active حلقة"
        }
        return NotificationCompat.Builder(this, OfflineDownloads.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("تنزيلات ZOETX")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, pct ?: 0, pct == null)
            .build()
    }

    private fun ensureDownloadChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.createNotificationChannel(
            NotificationChannel(
                OfflineDownloads.CHANNEL_DOWNLOADS,
                "التنزيلات",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "حالة تنزيل الحلقات للمشاهدة بدون إنترنت"
            }
        )
    }

    companion object {
        private const val FOREGROUND_NOTIFICATION_ID = 4201
    }
}

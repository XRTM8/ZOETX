package com.otium.zoet.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class NewEpisodeWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!NotificationHelper.hasPermission(applicationContext)) return Result.success()
        val db = ZoetDatabase.getInstance(applicationContext)
        val repo = ZoetRepository()
        val cache = OfflineCache(applicationContext)
        val favourites = db.getFavourites()
            .filter { it.kind != "movies" && it.url.isNotBlank() }
            .take(MAX_CHECKED_SERIES)

        favourites.forEach { item ->
            val previousCount = cache.loadDetail(item.url)?.episodes?.size ?: 0
            repo.fetchDetail(item.url, item.kind).onSuccess { detail ->
                val latestCount = detail.episodes.size
                cache.saveDetail(item.url, detail)
                if (previousCount > 0 && latestCount > previousCount) {
                    val newestEp = detail.episodes.maxByOrNull { it.number }?.number ?: latestCount
                    NotificationHelper.showNewEpisode(
                        context = applicationContext,
                        seriesTitle = item.title,
                        episodeNumber = newestEp,
                        notificationId = item.url.hashCode()
                    )
                }
            }
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "zoet_new_episode_check"
        private const val MAX_CHECKED_SERIES = 10

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()
            val req = PeriodicWorkRequestBuilder<NewEpisodeWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}

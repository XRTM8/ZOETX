package com.otium.zoet.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

@Serializable
private data class EpisodeWatermark(
    val season: Int = 1,
    val episode: Int = 0
)

class NewEpisodeWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, false)) return Result.success()
        if (!NotificationHelper.hasPermission(applicationContext)) return Result.success()

        val db = ZoetDatabase.getInstance(applicationContext)
        val favourites = runCatching {
            db.getFavourites()
                .filter { it.kind != "movies" && it.url.isNotBlank() }
                .distinctBy { it.url }
                .take(MAX_CHECKED_SERIES)
        }.getOrElse {
            return if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }

        if (favourites.isEmpty()) return Result.success()

        val repo = ZoetRepository()
        val cache = OfflineCache(applicationContext)
        val watermarks = loadWatermarks(prefs.getString(KEY_WATERMARKS, null)).toMutableMap()
        val activeUrls = favourites.map { it.url }.toSet()
        // Prune removed series so preference storage stays bounded.
        watermarks.keys.retainAll(activeUrls)

        var successCount = 0
        var failureCount = 0

        for (item in favourites) {
            currentCoroutineContext().ensureActive()
            val cachedBaseline = cache.loadDetail(item.url)
                ?.episodes
                ?.let { highestEpisode(it) }
            val previous = watermarks[item.url] ?: cachedBaseline

            val result: kotlin.Result<DetailData> = try {
                repo.fetchDetail(item.url, item.kind)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                kotlin.Result.failure(e)
            }

            result.onSuccess { detail ->
                successCount += 1
                runCatching { cache.saveDetail(item.url, detail) }
                val latest = highestEpisode(detail.episodes) ?: return@onSuccess
                val prev = previous
                // Only notify after a real baseline exists and a strictly newer (season, episode) appears.
                if (prev != null && isNewerEpisode(latest, prev)) {
                    NotificationHelper.showNewEpisode(
                        context = applicationContext,
                        seriesTitle = item.title,
                        episodeNumber = latest.episode,
                        notificationId = "${item.url}#s${latest.season}e${latest.episode}".hashCode(),
                        itemUrl = item.url
                    )
                }
                watermarks[item.url] = latest
            }.onFailure { err ->
                if (err is CancellationException) throw err
                failureCount += 1
            }
        }

        runCatching {
            prefs.edit()
                .putString(KEY_WATERMARKS, json.encodeToString(watermarks))
                .apply()
        }

        return if (successCount == 0 && failureCount > 0 && runAttemptCount < MAX_RETRIES) {
            Result.retry()
        } else {
            Result.success()
        }
    }

    private fun highestEpisode(episodes: List<EpisodeItem>): EpisodeWatermark? {
        val ep = episodes.maxWithOrNull(compareBy<EpisodeItem> { it.season }.thenBy { it.number })
            ?: return null
        return if (ep.number > 0) EpisodeWatermark(season = ep.season.coerceAtLeast(1), episode = ep.number) else null
    }

    private fun isNewerEpisode(candidate: EpisodeWatermark, baseline: EpisodeWatermark): Boolean {
        return candidate.season > baseline.season ||
            (candidate.season == baseline.season && candidate.episode > baseline.episode)
    }

    private fun loadWatermarks(raw: String?): Map<String, EpisodeWatermark> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, EpisodeWatermark>>(raw)
        }.getOrDefault(emptyMap())
    }

    companion object {
        const val PREFS_NAME = "zoet_notif"
        const val KEY_ENABLED = "episodes_enabled"
        private const val KEY_WATERMARKS = "episode_watermarks_v1"
        private const val UNIQUE_WORK_NAME = "zoet_new_episode_check"
        private const val MAX_CHECKED_SERIES = 10
        private const val MAX_RETRIES = 3
        private val json = Json { ignoreUnknownKeys = true }

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()
            val req = PeriodicWorkRequestBuilder<NewEpisodeWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                .build()
            runCatching {
                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    req
                )
            }
        }

        fun cancel(context: Context) {
            runCatching {
                WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
            }
        }
    }
}

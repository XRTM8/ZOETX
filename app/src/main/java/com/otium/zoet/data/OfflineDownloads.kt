package com.otium.zoet.data

import android.content.Context
import android.net.Uri
import android.os.StatFs
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.Executors

@OptIn(UnstableApi::class)
object OfflineDownloads {
    const val CHANNEL_DOWNLOADS = "downloads"
    private const val MIN_FREE_BYTES = 500L * 1024L * 1024L // 500 MB safety floor

    @Volatile
    private var cache: SimpleCache? = null

    @Volatile
    private var databaseProvider: StandaloneDatabaseProvider? = null

    @Volatile
    private var downloadManager: DownloadManager? = null

    fun downloadsDir(context: Context): File {
        val base = context.applicationContext.getExternalFilesDir(null) ?: context.applicationContext.filesDir
        return File(base, "zoet_downloads").apply { mkdirs() }
    }

    fun getDatabaseProvider(context: Context): StandaloneDatabaseProvider {
        return databaseProvider ?: synchronized(this) {
            databaseProvider ?: StandaloneDatabaseProvider(context.applicationContext).also {
                databaseProvider = it
            }
        }
    }

    fun getCache(context: Context): SimpleCache {
        return cache ?: synchronized(this) {
            cache ?: SimpleCache(
                downloadsDir(context),
                NoOpCacheEvictor(),
                getDatabaseProvider(context)
            ).also { cache = it }
        }
    }

    fun getDownloadManager(context: Context): DownloadManager {
        return downloadManager ?: synchronized(this) {
            downloadManager ?: run {
                val app = context.applicationContext
                val httpFactory = DefaultHttpDataSource.Factory()
                    .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                    .setDefaultRequestProperties(mapOf("Referer" to "https://cinemana.shabakaty.com/"))
                    .setConnectTimeoutMs(12_000)
                    .setReadTimeoutMs(25_000)
                    .setAllowCrossProtocolRedirects(true)
                DownloadManager(
                    app,
                    getDatabaseProvider(app),
                    getCache(app),
                    httpFactory,
                    Executors.newFixedThreadPool(2)
                ).apply {
                    maxParallelDownloads = 2
                }.also { downloadManager = it }
            }
        }
    }

    fun hasEnoughStorage(context: Context, minBytes: Long = MIN_FREE_BYTES): Boolean {
        return runCatching {
            val dir = downloadsDir(context)
            StatFs(dir.absolutePath).availableBytes >= minBytes
        }.getOrDefault(false)
    }

    fun usedBytes(context: Context): Long {
        return runCatching {
            downloadsDir(context)
                .walkTopDown()
                .filter { it.isFile }
                .sumOf { it.length() }
        }.getOrDefault(0L)
    }

    fun downloadIdFor(episodeUrl: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(episodeUrl.toByteArray())
            .take(12)
            .joinToString("") { "%02x".format(it) }

    fun startDownload(context: Context, episodeUrl: String, streamUrl: String): Boolean {
        if (episodeUrl.isBlank() || !streamUrl.startsWith("http", ignoreCase = true)) return false
        if (!hasEnoughStorage(context)) return false
        val id = downloadIdFor(episodeUrl)
        val request = DownloadRequest.Builder(id, Uri.parse(streamUrl)).build()
        return runCatching {
            DownloadService.sendAddDownload(
                context.applicationContext,
                ZoetDownloadService::class.java,
                request,
                /* foreground = */ true
            )
            true
        }.getOrDefault(false)
    }

    fun removeDownload(context: Context, episodeUrl: String) {
        val id = downloadIdFor(episodeUrl)
        runCatching {
            DownloadService.sendRemoveDownload(
                context.applicationContext,
                ZoetDownloadService::class.java,
                id,
                /* foreground = */ false
            )
        }
    }

    fun listDownloads(context: Context): List<Download> {
        val result = mutableListOf<Download>()
        runCatching {
            getDownloadManager(context).downloadIndex.getDownloads().use { cursor ->
                while (cursor.moveToNext()) {
                    result.add(cursor.download)
                }
            }
        }
        return result
    }
}

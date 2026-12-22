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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors

@Serializable
data class DownloadMeta(
    val id: String,
    val seriesTitle: String,
    val episodeNumber: Int = 0,
    val episodeTitle: String = "",
    val episodeUrl: String = "",
    val itemUrl: String = "",
    val poster: String = "",
    val kind: String = "series",
    val quality: String = "",
    val streamUrl: String = "",
    val subtitleLocalPath: String = "",
    val subtitleLang: String = "ar",
    val subtitleLabel: String = "العربية"
)

@OptIn(UnstableApi::class)
object OfflineDownloads {
    const val CHANNEL_DOWNLOADS = "downloads"
    private const val MIN_FREE_BYTES = 500L * 1024L * 1024L // 500 MB safety floor
    private const val META_FILE = "downloads_meta.json"
    private val json = Json { ignoreUnknownKeys = true }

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

    private fun subsDir(context: Context): File = File(downloadsDir(context), "subs").apply { mkdirs() }
    private fun metaFile(context: Context): File = File(downloadsDir(context), META_FILE)

    fun loadAllMeta(context: Context): Map<String, DownloadMeta> {
        val f = metaFile(context)
        if (!f.exists()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, DownloadMeta>>(f.readText())
        }.getOrDefault(emptyMap())
    }

    private fun saveAllMeta(context: Context, map: Map<String, DownloadMeta>) {
        runCatching {
            metaFile(context).writeText(json.encodeToString(map))
        }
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

    suspend fun downloadSubtitleFile(context: Context, id: String, rawUrl: String): String =
        withContext(Dispatchers.IO) {
            if (!rawUrl.startsWith("http", ignoreCase = true)) return@withContext ""
            var conn: HttpURLConnection? = null
            try {
                val clean = rawUrl.substringBefore('?').lowercase()
                val ext = when {
                    clean.endsWith(".srt") -> "srt"
                    clean.endsWith(".ass") || clean.endsWith(".ssa") -> "ass"
                    else -> "vtt"
                }
                val out = File(subsDir(context), "$id.$ext")
                conn = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    instanceFollowRedirects = true
                    if (url.host.endsWith("shabakaty.com", ignoreCase = true)) {
                        setRequestProperty("Referer", "https://cinemana.shabakaty.com/")
                    }
                }
                if (conn.responseCode !in 200..299) {
                    runCatching { conn.errorStream?.close() }
                    return@withContext ""
                }
                conn.inputStream.use { input ->
                    out.outputStream().use { output -> input.copyTo(output) }
                }
                out.absolutePath
            } catch (_: Throwable) {
                ""
            } finally {
                conn?.disconnect()
            }
        }

    fun startDownload(
        context: Context,
        episodeUrl: String,
        streamUrl: String,
        meta: DownloadMeta? = null
    ): Boolean {
        if (episodeUrl.isBlank() || !streamUrl.startsWith("http", ignoreCase = true)) return false
        if (!hasEnoughStorage(context)) return false
        val id = downloadIdFor(episodeUrl)
        val request = DownloadRequest.Builder(id, Uri.parse(streamUrl)).build()
        val ok = runCatching {
            DownloadService.sendAddDownload(
                context.applicationContext,
                ZoetDownloadService::class.java,
                request,
                /* foreground = */ true
            )
            true
        }.getOrDefault(false)
        if (ok && meta != null) {
            val map = loadAllMeta(context).toMutableMap()
            map[id] = meta.copy(id = id, streamUrl = streamUrl)
            saveAllMeta(context, map)
        }
        return ok
    }

    fun removeDownloadById(context: Context, id: String) {
        val map = loadAllMeta(context).toMutableMap()
        val removed = map.remove(id)
        if (removed != null && removed.subtitleLocalPath.isNotBlank()) {
            runCatching { File(removed.subtitleLocalPath).delete() }
        }
        saveAllMeta(context, map)
        runCatching {
            DownloadService.sendRemoveDownload(
                context.applicationContext,
                ZoetDownloadService::class.java,
                id,
                /* foreground = */ false
            )
        }
    }

    fun removeDownload(context: Context, episodeUrl: String) {
        removeDownloadById(context, downloadIdFor(episodeUrl))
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

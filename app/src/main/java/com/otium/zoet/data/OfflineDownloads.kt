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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory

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
    private const val MAX_SUBTITLE_BYTES = 5L * 1024L * 1024L // 5 MB safety cap
    private const val META_FILE = "downloads_meta.json"
    private const val META_TMP_FILE = "downloads_meta.json.tmp"
    private val json = Json { ignoreUnknownKeys = true }
    private val metaLock = Any()

    @Volatile
    private var cache: SimpleCache? = null

    @Volatile
    private var databaseProvider: StandaloneDatabaseProvider? = null

    @Volatile
    private var downloadManager: DownloadManager? = null

    fun downloadsDir(context: Context): File {
        val app = context.applicationContext
        val base = app.getExternalFilesDir(null)?.takeIf { it.canWrite() || it.mkdirs() } ?: app.filesDir
        return File(base, "zoet_downloads").apply { mkdirs() }
    }

    private fun subsDir(context: Context): File = File(downloadsDir(context), "subs").apply { mkdirs() }
    private fun metaFile(context: Context): File = File(downloadsDir(context), META_FILE)
    private fun metaTmpFile(context: Context): File = File(downloadsDir(context), META_TMP_FILE)

    fun loadAllMeta(context: Context): Map<String, DownloadMeta> = synchronized(metaLock) {
        val f = metaFile(context)
        if (!f.exists()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, DownloadMeta>>(f.readText())
        }.getOrDefault(emptyMap())
    }

    private fun saveAllMetaLocked(context: Context, map: Map<String, DownloadMeta>) {
        runCatching {
            val tmp = metaTmpFile(context)
            val target = metaFile(context)
            tmp.writeText(json.encodeToString(map))
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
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
                val threadFactory = ThreadFactory { runnable ->
                    Thread(runnable, "zoet-dl-worker").apply { isDaemon = true }
                }
                DownloadManager(
                    app,
                    getDatabaseProvider(app),
                    getCache(app),
                    httpFactory,
                    Executors.newFixedThreadPool(2, threadFactory)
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
            val root = downloadsDir(context)
            var total = 0L
            root.walkTopDown().maxDepth(4).forEach { file ->
                if (file.isFile) total += file.length()
            }
            total
        }.getOrDefault(0L)
    }

    fun downloadIdFor(episodeUrl: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(episodeUrl.toByteArray(Charsets.UTF_8))
            .take(12)
            .joinToString("") { "%02x".format(it) }

    suspend fun downloadSubtitleFile(context: Context, id: String, rawUrl: String): String =
        withContext(Dispatchers.IO) {
            if (!isHttpUrl(rawUrl) || id.isBlank()) return@withContext ""
            var conn: HttpURLConnection? = null
            var tmp: File? = null
            try {
                val clean = rawUrl.substringBefore('?').lowercase()
                val ext = when {
                    clean.endsWith(".srt") -> "srt"
                    clean.endsWith(".ass") || clean.endsWith(".ssa") -> "ass"
                    else -> "vtt"
                }
                val safeId = id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
                if (safeId.isEmpty()) return@withContext ""
                val out = File(subsDir(context), "$safeId.$ext")
                tmp = File(subsDir(context), "$safeId.$ext.tmp")
                val parsed = URL(rawUrl)
                conn = (parsed.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    instanceFollowRedirects = true
                    if (parsed.host.orEmpty().endsWith("shabakaty.com", ignoreCase = true)) {
                        setRequestProperty("Referer", "https://cinemana.shabakaty.com/")
                    }
                }
                if (conn.responseCode !in 200..299) {
                    runCatching { conn.errorStream?.close() }
                    return@withContext ""
                }
                var written = 0L
                val buf = ByteArray(8 * 1024)
                conn.inputStream.use { input ->
                    tmp.outputStream().use { output ->
                        while (true) {
                            coroutineContext.ensureActive()
                            val n = input.read(buf)
                            if (n == -1) break
                            written += n
                            if (written > MAX_SUBTITLE_BYTES) {
                                tmp.delete()
                                return@withContext ""
                            }
                            output.write(buf, 0, n)
                        }
                    }
                }
                if (written <= 0L) {
                    tmp.delete()
                    return@withContext ""
                }
                if (!tmp.renameTo(out)) {
                    tmp.copyTo(out, overwrite = true)
                    tmp.delete()
                }
                out.absolutePath
            } catch (e: CancellationException) {
                runCatching { tmp?.delete() }
                throw e
            } catch (_: Throwable) {
                runCatching { tmp?.delete() }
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
        if (episodeUrl.isBlank() || !isHttpUrl(streamUrl)) return false
        val app = context.applicationContext
        if (!hasEnoughStorage(app)) return false
        val id = downloadIdFor(episodeUrl)
        val request = DownloadRequest.Builder(id, Uri.parse(streamUrl)).build()
        val prevMeta = if (meta != null) {
            synchronized(metaLock) {
                val map = loadAllMeta(app).toMutableMap()
                val old = map[id]
                map[id] = meta.copy(id = id, streamUrl = streamUrl)
                saveAllMetaLocked(app, map)
                old
            }
        } else null

        val ok = enqueueAdd(app, request)
        if (!ok && meta != null) {
            synchronized(metaLock) {
                val map = loadAllMeta(app).toMutableMap()
                if (prevMeta != null) map[id] = prevMeta else map.remove(id)
                saveAllMetaLocked(app, map)
            }
        }
        return ok
    }

    fun retryDownload(context: Context, id: String): Boolean {
        val app = context.applicationContext
        val meta = loadAllMeta(app)[id] ?: return false
        if (!isHttpUrl(meta.streamUrl)) return false
        if (!hasEnoughStorage(app)) return false
        val request = DownloadRequest.Builder(id, Uri.parse(meta.streamUrl)).build()
        return enqueueAdd(app, request)
    }

    private fun enqueueAdd(app: Context, request: DownloadRequest): Boolean {
        val foregroundAttempt = runCatching {
            DownloadService.sendAddDownload(
                app,
                ZoetDownloadService::class.java,
                request,
                /* foreground = */ true
            )
            true
        }.getOrDefault(false)
        if (foregroundAttempt) return true
        // Android 12+ may restrict starting a foreground service in background states.
        return runCatching {
            DownloadService.sendAddDownload(
                app,
                ZoetDownloadService::class.java,
                request,
                /* foreground = */ false
            )
            true
        }.getOrDefault(false)
    }

    fun removeDownloadById(context: Context, id: String) {
        val app = context.applicationContext
        val removed = synchronized(metaLock) {
            val map = loadAllMeta(app).toMutableMap()
            val entry = map.remove(id)
            saveAllMetaLocked(app, map)
            entry
        }
        if (removed != null && removed.subtitleLocalPath.isNotBlank()) {
            runCatching { File(removed.subtitleLocalPath).delete() }
        }
        runCatching {
            DownloadService.sendRemoveDownload(
                app,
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
        return result.sortedWith(
            compareByDescending<Download> {
                it.state == Download.STATE_DOWNLOADING || it.state == Download.STATE_QUEUED
            }.thenByDescending { it.updateTimeMs }
        )
    }

    private fun isHttpUrl(raw: String): Boolean {
        val lower = raw.trim().lowercase()
        return lower.startsWith("https://") || lower.startsWith("http://")
    }
}

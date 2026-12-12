package com.otium.zoet.data

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import com.otium.zoet.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionName: String,
    val downloadUrl: String
)

object UpdateChecker {
    private const val RELEASES_URL = "https://api.github.com/repos/XRTM8/ZOETX/releases/latest"
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkForUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(RELEASES_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val root = json.parseToJsonElement(body).jsonObject
            val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull?.removePrefix("v")?.trim().orEmpty()
            if (tag.isEmpty() || !isNewerVersion(tag, BuildConfig.VERSION_NAME)) return@runCatching null

            val isArm64 = Build.SUPPORTED_ABIS.any { it == "arm64-v8a" }
            val preferredName = if (isArm64) "arm64-v8a" else "universal"
            val assets = root["assets"]?.jsonArray.orEmpty()
            val matched = assets.firstOrNull {
                val name = it.jsonObject["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                name.endsWith(".apk") && name.contains(preferredName, ignoreCase = true)
            } ?: assets.firstOrNull {
                val name = it.jsonObject["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                name.endsWith(".apk")
            }

            val url = matched?.jsonObject?.get("browser_download_url")?.jsonPrimitive?.contentOrNull.orEmpty()
            if (url.isEmpty()) null else AppUpdateInfo(versionName = tag, downloadUrl = url)
        }.getOrNull()
    }

    suspend fun downloadAndInstall(context: Context, url: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(dir, "zoet-update.apk")
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 30000
                instanceFollowRedirects = true
            }
            if (conn.responseCode !in 200..299) return@runCatching false
            conn.inputStream.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun isNewerVersion(remote: String, local: String): Boolean {
        val r = remote.split(".").map { it.toIntOrNull() ?: 0 }
        val l = local.split(".").map { it.toIntOrNull() ?: 0 }
        val max = maxOf(r.size, l.size)
        for (i in 0 until max) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv > lv
        }
        return false
    }
}

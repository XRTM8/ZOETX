package com.otium.zoet.data

import android.net.Uri
import com.krmzi.app.RustApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ZoetRepository {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    suspend fun fetchHome(kind: String, page: Int): Result<CataloguePage> = withContext(Dispatchers.IO) {
        runCatching {
            withTimeout(15_000L) {
                val endpoint = if (kind == "movies") {
                    "/api/episodes?page=$page"
                } else {
                    "/api/series?page=$page"
                }
                val raw = RustApi.request(endpoint)
                parseCataloguePage(raw, kind, page)
            }
        }
    }

    suspend fun search(query: String, page: Int = 1): Result<CataloguePage> = withContext(Dispatchers.IO) {
        runCatching {
            withTimeout(15_000L) {
                val encoded = Uri.encode(query.trim())
                val raw = RustApi.request("/api/search?q=$encoded&page=$page")
                parseCataloguePage(raw, "series", page)
            }
        }
    }

    suspend fun fetchDetail(url: String, kind: String): Result<DetailData> = withContext(Dispatchers.IO) {
        runCatching {
            withTimeout(15_000L) {
                val encoded = Uri.encode(url)
                val endpoint = if (kind == "movies" || kind == "movie") {
                    "/api/episode/detail?url=$encoded"
                } else {
                    "/api/series/detail?url=$encoded"
                }
                val raw = RustApi.request(endpoint)
                parseDetail(raw)
            }
        }
    }

    suspend fun fetchEpisodeMedia(url: String): Result<EpisodeMedia> =
        withContext(Dispatchers.IO) {
            runCatching {
                withTimeout(15_000L) {
                    val encoded = Uri.encode(url)
                    val raw = RustApi.request("/api/episode/detail?url=$encoded")
                    val root = json.parseToJsonElement(raw).jsonObject
                    val err = root["error"]?.jsonPrimitive?.contentOrNull?.trim()
                    if (!err.isNullOrEmpty()) error(err)
                    EpisodeMedia(
                        streams = extractStreamList(root),
                        subtitles = extractSubtitles(root)
                    )
                }
            }
        }

    internal fun parseCataloguePage(raw: String, defaultKind: String, requestedPage: Int): CataloguePage {
        val root = json.parseToJsonElement(raw).jsonObject
        val err = root["error"]?.jsonPrimitive?.contentOrNull?.trim()
        if (!err.isNullOrEmpty()) error(err)

        val itemsArray = root["series"]?.jsonArray
            ?: root["episodes"]?.jsonArray
            ?: root["results"]?.jsonArray
            ?: root["items"]?.jsonArray
            ?: JsonArray(emptyList())

        val items = itemsArray.mapNotNull { el ->
            val obj = el.jsonObject
            val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val url = obj["url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (title.isEmpty() || url.isEmpty()) return@mapNotNull null
            val mediaType = obj["mediaType"]?.jsonPrimitive?.contentOrNull
            val resolvedKind = if (mediaType == "movie") "movies" else defaultKind
            CatalogueItem(
                id = url,
                title = title,
                poster = obj["artwork"]?.jsonPrimitive?.contentOrNull
                    ?: obj["thumbnail"]?.jsonPrimitive?.contentOrNull
                    ?: obj["poster"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                url = url,
                source = "cinemana",
                kind = resolvedKind,
                year = obj["year"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                rating = obj["rating"]?.jsonPrimitive?.contentOrNull
                    ?.takeIf { it != "0" && it != "0.0" }.orEmpty()
            )
        }

        val page = root["page"]?.jsonPrimitive?.intOrNull ?: requestedPage
        val hasNext = root["hasNext"]?.jsonPrimitive?.booleanOrNull ?: false
        val nextPage = root["nextPage"]?.jsonPrimitive?.intOrNull
        return CataloguePage(
            items = items.distinctBy { it.url },
            page = page,
            hasNext = hasNext,
            nextPage = nextPage
        )
    }

    internal fun parseDetail(raw: String): DetailData {
        val root = json.parseToJsonElement(raw).jsonObject
        val err = root["error"]?.jsonPrimitive?.contentOrNull?.trim()
        if (!err.isNullOrEmpty()) error(err)

        val episodes = root["episodes"]?.jsonArray?.mapIndexedNotNull { idx, el ->
            val obj = el.jsonObject
            val url = obj["url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (url.isEmpty()) return@mapIndexedNotNull null
            val epNum = obj["episodeNum"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
                ?: obj["number"]?.jsonPrimitive?.intOrNull
                ?: (idx + 1)
            val seasonNum = obj["season"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 1
            EpisodeItem(
                number = epNum,
                season = seasonNum,
                title = obj["title"]?.jsonPrimitive?.contentOrNull ?: "الحلقة $epNum",
                url = url,
                poster = obj["artwork"]?.jsonPrimitive?.contentOrNull
                    ?: obj["thumbnail"]?.jsonPrimitive?.contentOrNull.orEmpty()
            )
        }.orEmpty().distinctBy { it.url }.sortedWith(compareBy({ it.season }, { it.number }))

        val genres = root["genres"]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

        val actors = root["actors"]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }
            ?.filter { it.isNotEmpty() }
            ?.take(6)
            .orEmpty()

        return DetailData(
            title = root["title"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            poster = root["poster"]?.jsonPrimitive?.contentOrNull
                ?: root["artwork"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            description = root["story"]?.jsonPrimitive?.contentOrNull
                ?: root["description"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            year = root["year"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            rating = root["rating"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            duration = root["duration"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            genres = genres,
            actors = actors,
            episodes = episodes,
            streams = extractStreamList(root),
            subtitles = extractSubtitles(root)
        )
    }

    private fun extractStreamList(root: JsonObject): List<StreamSource> {
        val arr = root["directStreams"]?.jsonArray
            ?: root["streams"]?.jsonArray
            ?: root["servers"]?.jsonArray
            ?: return emptyList()

        return arr.mapNotNull { el ->
            val obj = el.jsonObject
            val url = obj["url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (url.isEmpty()) return@mapNotNull null
            StreamSource(
                label = obj["quality"]?.jsonPrimitive?.contentOrNull
                    ?: obj["label"]?.jsonPrimitive?.contentOrNull
                    ?: "تلقائي",
                url = url,
                kind = obj["type"]?.jsonPrimitive?.contentOrNull ?: "mp4",
                server = obj["provider"]?.jsonPrimitive?.contentOrNull ?: "cinemana"
            )
        }.sortedByDescending { src ->
            Regex("\\d+").find(src.label)?.value?.toIntOrNull() ?: 0
        }
    }

    private fun extractSubtitles(root: JsonObject): List<SubtitleTrack> {
        val arr = root["subtitles"]?.jsonArray ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el.jsonObject
            val url = obj["url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (url.isEmpty()) return@mapNotNull null
            SubtitleTrack(
                url = url,
                lang = obj["lang"]?.jsonPrimitive?.contentOrNull ?: "ar",
                label = obj["label"]?.jsonPrimitive?.contentOrNull ?: "العربية"
            )
        }
    }
}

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
                    "/api/movies?page=$page"
                } else {
                    "/api/home?page=$page"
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
            val encoded = Uri.encode(url)
            val endpoint = if (kind == "movies") {
                "/api/movie/detail?url=$encoded"
            } else {
                "/api/series/detail?url=$encoded"
            }
            val raw = RustApi.request(endpoint)
            parseDetail(raw)
        }
    }

    suspend fun fetchEpisodeStreams(url: String, server: String? = null): Result<List<StreamSource>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encoded = Uri.encode(url)
                val serverParam = if (!server.isNullOrBlank()) "&server=${Uri.encode(server)}" else ""
                val raw = RustApi.request("/api/episode/detail?url=$encoded$serverParam")
                parseStreams(raw)
            }
        }

    private fun parseCataloguePage(raw: String, defaultKind: String, requestedPage: Int): CataloguePage {
        val root = json.parseToJsonElement(raw).jsonObject
        val err = root["error"]?.jsonPrimitive?.contentOrNull?.trim()
        if (!err.isNullOrEmpty()) error(err)
        val itemsArray = root["items"]?.jsonArray
            ?: root["results"]?.jsonArray
            ?: root["data"]?.jsonArray
            ?: JsonArray(emptyList())

        val items = itemsArray.mapNotNull { el ->
            val obj = el.jsonObject
            val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val url = obj["url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (title.isEmpty() || url.isEmpty()) return@mapNotNull null
            CatalogueItem(
                id = obj["id"]?.jsonPrimitive?.contentOrNull ?: url,
                title = title,
                poster = obj["poster"]?.jsonPrimitive?.contentOrNull
                    ?: obj["image"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                url = url,
                source = obj["source"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                kind = obj["kind"]?.jsonPrimitive?.contentOrNull ?: defaultKind,
                year = obj["year"]?.jsonPrimitive?.contentOrNull.orEmpty()
            )
        }

        val page = root["page"]?.jsonPrimitive?.intOrNull ?: requestedPage
        val hasNext = root["hasNext"]?.jsonPrimitive?.booleanOrNull ?: false
        val nextPage = root["nextPage"]?.jsonPrimitive?.intOrNull
        return CataloguePage(items = items, page = page, hasNext = hasNext, nextPage = nextPage)
    }

    private fun parseDetail(raw: String): DetailData {
        val root = json.parseToJsonElement(raw).jsonObject
        val err = root["error"]?.jsonPrimitive?.contentOrNull?.trim()
        if (!err.isNullOrEmpty()) error(err)
        val episodes = root["episodes"]?.jsonArray?.mapIndexedNotNull { idx, el ->
            val obj = el.jsonObject
            val url = obj["url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (url.isEmpty()) return@mapIndexedNotNull null
            EpisodeItem(
                number = obj["number"]?.jsonPrimitive?.intOrNull ?: (idx + 1),
                title = obj["title"]?.jsonPrimitive?.contentOrNull ?: "الحلقة ${idx + 1}",
                url = url,
                poster = obj["poster"]?.jsonPrimitive?.contentOrNull.orEmpty()
            )
        }.orEmpty()

        val streams = extractStreamList(root)
        return DetailData(
            title = root["title"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            poster = root["poster"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            description = root["description"]?.jsonPrimitive?.contentOrNull
                ?: root["story"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            year = root["year"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            episodes = episodes,
            streams = streams
        )
    }

    private fun parseStreams(raw: String): List<StreamSource> {
        val root = json.parseToJsonElement(raw).jsonObject
        val err = root["error"]?.jsonPrimitive?.contentOrNull?.trim()
        if (!err.isNullOrEmpty()) error(err)
        return extractStreamList(root)
    }

    private fun extractStreamList(root: JsonObject): List<StreamSource> {
        val arr = root["streams"]?.jsonArray
            ?: root["servers"]?.jsonArray
            ?: root["sources"]?.jsonArray
            ?: return emptyList()

        return arr.mapNotNull { el ->
            val obj = el.jsonObject
            val url = obj["url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (url.isEmpty()) return@mapNotNull null
            StreamSource(
                label = obj["label"]?.jsonPrimitive?.contentOrNull
                    ?: obj["name"]?.jsonPrimitive?.contentOrNull
                    ?: "سيرفر",
                url = url,
                kind = obj["kind"]?.jsonPrimitive?.contentOrNull ?: "hls",
                server = obj["server"]?.jsonPrimitive?.contentOrNull
                    ?: obj["id"]?.jsonPrimitive?.contentOrNull.orEmpty()
            )
        }
    }
}

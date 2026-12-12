package com.otium.zoet.data

import kotlinx.serialization.Serializable

@Serializable
data class CatalogueItem(
    val id: String = "",
    val title: String = "",
    val poster: String = "",
    val url: String = "",
    val source: String = "",
    val kind: String = "series",
    val year: String = ""
)

@Serializable
data class CataloguePage(
    val items: List<CatalogueItem> = emptyList(),
    val page: Int = 1,
    val hasNext: Boolean = false,
    val nextPage: Int? = null
)

@Serializable
data class EpisodeItem(
    val number: Int = 0,
    val season: Int = 1,
    val title: String = "",
    val url: String = "",
    val poster: String = ""
)

@Serializable
data class StreamSource(
    val label: String = "",
    val url: String = "",
    val kind: String = "hls",
    val server: String = ""
)

@Serializable
data class DetailData(
    val title: String = "",
    val poster: String = "",
    val description: String = "",
    val year: String = "",
    val episodes: List<EpisodeItem> = emptyList(),
    val streams: List<StreamSource> = emptyList()
)

@Serializable
data class HistoryEntry(
    val id: String,
    val title: String,
    val poster: String,
    val url: String,
    val kind: String,
    val episodeNumber: Int = 0,
    val episodeTitle: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

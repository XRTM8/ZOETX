package com.otium.zoet.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "zoet_store")

class LocalStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val favouritesKey = stringPreferencesKey("favourites_v1")
    private val historyKey = stringPreferencesKey("history_v1")
    private val episodeProgressKey = stringPreferencesKey("episode_progress_v1")
    private val preferredQualityKey = stringPreferencesKey("preferred_quality_v1")
    private val recentSearchesKey = stringPreferencesKey("recent_searches_v1")

    val favourites: Flow<List<CatalogueItem>> = context.dataStore.data.map { prefs ->
        val raw = prefs[favouritesKey] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<CatalogueItem>>(raw) }.getOrDefault(emptyList())
    }

    val history: Flow<List<HistoryEntry>> = context.dataStore.data.map { prefs ->
        val raw = prefs[historyKey] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<HistoryEntry>>(raw) }.getOrDefault(emptyList())
    }

    val episodeProgress: Flow<Map<String, Float>> = context.dataStore.data.map { prefs ->
        val raw = prefs[episodeProgressKey] ?: return@map emptyMap()
        runCatching { json.decodeFromString<Map<String, Float>>(raw) }.getOrDefault(emptyMap())
    }

    val preferredQuality: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[preferredQualityKey]
    }

    val recentSearches: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[recentSearchesKey] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun toggleFavourite(item: CatalogueItem) {
        context.dataStore.edit { prefs ->
            val current = prefs[favouritesKey]
                ?.let { runCatching { json.decodeFromString<List<CatalogueItem>>(it) }.getOrNull() }
                .orEmpty()
                .toMutableList()
            val existingIdx = current.indexOfFirst { it.id == item.id || it.url == item.url }
            if (existingIdx >= 0) current.removeAt(existingIdx) else current.add(0, item)
            prefs[favouritesKey] = json.encodeToString(current)
        }
    }

    suspend fun saveHistory(entry: HistoryEntry) {
        context.dataStore.edit { prefs ->
            val current = prefs[historyKey]
                ?.let { runCatching { json.decodeFromString<List<HistoryEntry>>(it) }.getOrNull() }
                .orEmpty()
                .filterNot { it.id == entry.id || it.url == entry.url }
                .toMutableList()
            current.add(0, entry.copy(updatedAt = System.currentTimeMillis()))
            prefs[historyKey] = json.encodeToString(current.take(60))

            if (entry.episodeUrl.isNotEmpty() && entry.durationMs > 0L) {
                val progMap = prefs[episodeProgressKey]
                    ?.let { runCatching { json.decodeFromString<Map<String, Float>>(it) }.getOrNull() }
                    .orEmpty()
                    .toMutableMap()
                val ratio = (entry.positionMs.toFloat() / entry.durationMs.toFloat()).coerceIn(0f, 1f)
                progMap[entry.episodeUrl] = ratio
                prefs[episodeProgressKey] = json.encodeToString(progMap)
            }
        }
    }

    suspend fun removeHistory(url: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[historyKey]
                ?.let { runCatching { json.decodeFromString<List<HistoryEntry>>(it) }.getOrNull() }
                .orEmpty()
                .filterNot { it.url == url || it.id == url }
            prefs[historyKey] = json.encodeToString(current)
        }
    }

    suspend fun clearAllHistory() {
        context.dataStore.edit { prefs ->
            prefs.remove(historyKey)
            prefs.remove(episodeProgressKey)
        }
    }

    suspend fun savePreferredQuality(quality: String) {
        context.dataStore.edit { prefs ->
            prefs[preferredQualityKey] = quality
        }
    }

    suspend fun clearPreferredQuality() {
        context.dataStore.edit { prefs ->
            prefs.remove(preferredQualityKey)
        }
    }

    suspend fun addSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[recentSearchesKey]
                ?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrNull() }
                .orEmpty()
                .filterNot { it.equals(clean, ignoreCase = true) }
                .toMutableList()
            current.add(0, clean)
            prefs[recentSearchesKey] = json.encodeToString(current.take(5))
        }
    }
}

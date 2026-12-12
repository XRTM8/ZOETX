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

    val favourites: Flow<List<CatalogueItem>> = context.dataStore.data.map { prefs ->
        val raw = prefs[favouritesKey] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<CatalogueItem>>(raw) }.getOrDefault(emptyList())
    }

    val history: Flow<List<HistoryEntry>> = context.dataStore.data.map { prefs ->
        val raw = prefs[historyKey] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<HistoryEntry>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun toggleFavourite(item: CatalogueItem) {
        context.dataStore.edit { prefs ->
            val current = prefs[favouritesKey]
                ?.let { runCatching { json.decodeFromString<List<CatalogueItem>>(it) }.getOrNull() }
                .orEmpty()
                .toMutableList()
            val existingIdx = current.indexOfFirst { it.id == item.id || it.url == item.url }
            if (existingIdx >= 0) {
                current.removeAt(existingIdx)
            } else {
                current.add(0, item)
            }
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
        }
    }
}

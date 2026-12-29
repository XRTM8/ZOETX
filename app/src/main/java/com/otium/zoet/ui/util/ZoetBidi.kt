package com.otium.zoet.ui.util

import java.util.Locale

/**
 * BiDi-safe helpers for the hybrid LTR chrome + RTL Arabic content architecture.
 */
object ZoetBidi {
    private const val RLI = "\u2067"
    private const val PDI = "\u2069"

    /**
     * Returns true when text contains Arabic script code points.
     */
    fun containsArabic(text: String): Boolean {
        for (ch in text) {
            if (ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' || ch in '\u08A0'..'\u08FF') {
                return true
            }
        }
        return false
    }

    /**
     * Isolates Arabic fragments so they never reorder neighboring LTR tokens/separators.
     */
    fun isolateIfArabic(text: String): String {
        val clean = text.trim().replace(RLI, "").replace(PDI, "")
        if (clean.isEmpty()) return ""
        return if (containsArabic(clean)) "$RLI$clean$PDI" else clean
    }

    /**
     * Wraps Arabic duration strings (e.g. "2 س 6 د") inside a Right-to-Left Isolate
     * so they never reverse inside an LTR metadata row.
     */
    fun formatDuration(raw: String): String {
        val trimmed = raw.trim().replace(RLI, "").replace(PDI, "")
        if (trimmed.isEmpty() || trimmed == "0") return ""
        if (trimmed.contains(':')) return trimmed
        if (trimmed.contains('س') || trimmed.contains('د')) return "$RLI$trimmed$PDI"
        val secs = trimmed.toDoubleOrNull() ?: return trimmed
        if (!secs.isFinite() || secs < 60.0) return ""
        val totalMins = (secs / 60.0).toInt()
        val hours = totalMins / 60
        val mins = totalMins % 60
        val core = when {
            hours > 0 && mins > 0 -> "$hours س $mins د"
            hours > 0 -> "$hours س"
            else -> "$mins د"
        }
        return "$RLI$core$PDI"
    }

    /**
     * Formats playback milliseconds as H:MM:SS or MM:SS with ASCII digits.
     */
    fun formatTimestamp(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    /**
     * Formats byte sizes cleanly using ASCII decimal numerals.
     */
    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1024L * 1024L * 1024L ->
                String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
            safe >= 1024L * 1024L ->
                String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
            safe >= 1024L ->
                String.format(Locale.US, "%d KB", safe / 1024L)
            else -> "$safe B"
        }
    }

    /**
     * Extracts a compact honest video quality tag (e.g. "4K", "1080p", "HDR") when present.
     */
    fun extractQualityBadge(raw: String): String? {
        val upper = raw.uppercase(Locale.US)
        return when {
            "2160" in upper || "4K" in upper || "UHD" in upper -> "4K"
            "HDR" in upper -> "HDR"
            "1080" in upper || "FHD" in upper -> "1080p"
            "720" in upper -> "720p"
            else -> null
        }
    }

    /**
     * Compact Arabic key ignoring spaces, hamza forms, ta-marbuta, and alif-maqsura.
     */
    fun compactArabicKey(raw: String): String = buildString {
        for (ch in raw.lowercase(Locale.ROOT)) {
            when (ch) {
                ' ', '\t', '\n', '\r', '-', '_', 'ـ' -> Unit
                'أ', 'إ', 'آ', 'ٱ' -> append('ا')
                'ة' -> append('ه')
                'ى', 'ئ' -> append('ي')
                'ؤ' -> append('و')
                in '\u064B'..'\u065F', '\u0670' -> Unit
                else -> append(ch)
            }
        }
    }

    /**
     * Returns true when two strings differ by at most `maxDist` edits (Levenshtein).
     */
    private fun withinEditDistance(a: String, b: String, maxDist: Int): Boolean {
        if (a == b) return true
        val la = a.length
        val lb = b.length
        if (kotlin.math.abs(la - lb) > maxDist) return false
        var prev = IntArray(lb + 1) { it }
        var curr = IntArray(lb + 1)
        for (i in 1..la) {
            curr[0] = i
            var rowMin = curr[0]
            for (j in 1..lb) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(prev[j] + 1, curr[j - 1] + 1, prev[j - 1] + cost)
                if (curr[j] < rowMin) rowMin = curr[j]
            }
            if (rowMin > maxDist) return false
            val tmp = prev; prev = curr; curr = tmp
        }
        return prev[lb] <= maxDist
    }

    /**
     * Deduplicates recent searches, collapsing whitespace variants and minor typos
     * (e.g. "مجرد اصدقاء", "مجرداصدقاء", "مجرداصدقاظ").
     */
    fun dedupeRecentSearches(items: List<String>): List<String> {
        val result = mutableListOf<String>()
        val seenKeys = mutableListOf<String>()
        for (raw in items) {
            val clean = raw.trim().replace(Regex("\\s+"), " ")
            if (clean.isEmpty()) continue
            val key = compactArabicKey(clean)
            if (key.isEmpty()) continue
            val maxDist = if (key.length >= 7) 1 else 0
            val isDup = seenKeys.any { existing ->
                existing == key || (maxDist > 0 && withinEditDistance(existing, key, maxDist))
            }
            if (!isDup) {
                result.add(clean)
                seenKeys.add(key)
            }
        }
        return result
    }
}

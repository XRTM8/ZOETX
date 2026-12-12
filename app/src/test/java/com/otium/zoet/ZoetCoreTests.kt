package com.otium.zoet

import com.otium.zoet.data.UpdateChecker
import com.otium.zoet.data.ZoetRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoetCoreTests {

    @Test
    fun `version comparison handles patch and minor bumps`() {
        assertTrue(UpdateChecker.isNewerVersion("1.2.3", "1.2.2"))
        assertTrue(UpdateChecker.isNewerVersion("1.3.0", "1.2.9"))
        assertFalse(UpdateChecker.isNewerVersion("1.2.2", "1.2.2"))
        assertFalse(UpdateChecker.isNewerVersion("1.2.1", "1.2.2"))
    }

    @Test
    fun `cinemana series catalogue parsing maps artwork and url`() {
        val raw = """
            {
              "page": 1,
              "hasNext": true,
              "series": [
                {
                  "url": "cinemana:1310480",
                  "title": "الخليفة",
                  "artwork": "https://cdn.example.com/poster.jpg",
                  "mediaType": "series",
                  "year": "2025"
                }
              ]
            }
        """.trimIndent()

        val page = ZoetRepository().parseCataloguePage(raw, "series", 1)
        assertTrue(page.hasNext)
        assertEquals(1, page.items.size)
        assertEquals("cinemana:1310480", page.items[0].url)
        assertEquals("https://cdn.example.com/poster.jpg", page.items[0].poster)
    }

    @Test
    fun `cinemana detail sorts episodes by season then number and qualities descending`() {
        val raw = """
            {
              "title": "تحت الارض",
              "rating": "8.5",
              "episodes": [
                {"url": "cinemana:20", "episodeNum": "1", "season": "2", "title": "الحلقة 1"},
                {"url": "cinemana:10", "episodeNum": "10", "season": "1", "title": "الحلقة 10"},
                {"url": "cinemana:2", "episodeNum": "2", "season": "1", "title": "الحلقة 2"}
              ],
              "directStreams": [
                {"quality": "360p", "url": "https://cdn.example.com/360.mp4"},
                {"quality": "1080p", "url": "https://cdn.example.com/1080.mp4"},
                {"quality": "720p", "url": "https://cdn.example.com/720.mp4"}
              ]
            }
        """.trimIndent()

        val detail = ZoetRepository().parseDetail(raw)
        assertEquals(listOf(1, 1, 2), detail.episodes.map { it.season })
        assertEquals(listOf(2, 10, 1), detail.episodes.map { it.number })
        assertEquals(listOf("1080p", "720p", "360p"), detail.streams.map { it.label })
    }
}

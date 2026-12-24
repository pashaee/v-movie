package com.example.v_movie.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TvCategoryTest {

    @Test
    fun `tv tab exposes exactly nine ordered categories`() {
        assertEquals(9, TvCategory.entries.size)
        assertEquals(9, TvCategory.ordered.size)
        assertEquals(
            listOf(
                TvCategory.PERSIAN,
                TvCategory.IRIB,
                TvCategory.NEWS,
                TvCategory.MOVIES,
                TvCategory.SPORTS,
                TvCategory.MUSIC,
                TvCategory.ENTERTAINMENT,
                TvCategory.KIDS,
                TvCategory.DOCUMENTARY,
            ),
            TvCategory.ordered,
        )
    }

    @Test
    fun `documentary category uses the iptv-org documentary playlist`() {
        assertEquals(
            "https://iptv-org.github.io/iptv/categories/documentary.m3u",
            TvCategory.DOCUMENTARY.playlistUrl,
        )
        assertEquals("documentary", TvCategory.DOCUMENTARY.id)
        assertEquals(TvCategory.DOCUMENTARY, TvCategory.fromId("documentary"))
    }

    @Test
    fun `every category uses its own playlist url`() {
        val expected = mapOf(
            TvCategory.PERSIAN to "https://iptv-org.github.io/iptv/languages/fas.m3u",
            TvCategory.IRIB to
                "https://raw.githubusercontent.com/Samhouston010/persiana-tv-epg/main/final.m3u",
            TvCategory.NEWS to "https://iptv-org.github.io/iptv/categories/news.m3u",
            TvCategory.MOVIES to "https://iptv-org.github.io/iptv/categories/movies.m3u",
            TvCategory.SPORTS to "https://iptv-org.github.io/iptv/categories/sports.m3u",
            TvCategory.MUSIC to "https://iptv-org.github.io/iptv/categories/music.m3u",
            TvCategory.ENTERTAINMENT to "https://iptv-org.github.io/iptv/categories/entertainment.m3u",
            TvCategory.KIDS to "https://iptv-org.github.io/iptv/categories/kids.m3u",
            TvCategory.DOCUMENTARY to
                "https://iptv-org.github.io/iptv/categories/documentary.m3u",
        )

        expected.forEach { (category, url) -> assertEquals(url, category.playlistUrl) }
        assertEquals(9, expected.values.toSet().size)
    }

    @Test
    fun `category ids are unique and round trip`() {
        assertEquals(9, TvCategory.entries.map { it.id }.toSet().size)
        TvCategory.entries.forEach { category ->
            assertTrue(category.id.isNotBlank())
            assertEquals(category, TvCategory.fromId(category.id))
        }
        assertEquals(null, TvCategory.fromId("unknown"))
    }
}

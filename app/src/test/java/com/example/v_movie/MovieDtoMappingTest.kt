package com.example.v_movie

import com.example.v_movie.data.mapper.toDomain
import com.example.v_movie.data.remote.dto.MovieDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Guards the DTO shape against a real payload returned by
 * `movie/by/filtres/0/created/0/{key}/` (trimmed).
 */
class MovieDtoMappingTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        isLenient = true
    }

    private val payload = """
        [{
          "id": 36634,
          "type": "movie",
          "title": "Mr Irrelevant ( نسخه پرده ای )",
          "description": "نام اصلی:     Mr Irrelevant\r\n\r\nامتیاز فیلم:  6.0/ 10",
          "year": 2026,
          "imdb": 6,
          "comment": true,
          "rating": 0,
          "duration": null,
          "downloadas": "2",
          "playas": "1",
          "classification": null,
          "image": "https://server-hi-speed-iran.info/uploads/cache/poster_thumb/a.jpg",
          "cover": "https://server-hi-speed-iran.info/uploads/cache/cover_thumb/b.jpg",
          "genres": [{"id": 10, "title": "درام"}, {"id": 17, "title": "ورزشی"}],
          "sources": [
            {"id": 552898, "quality": "تیزر", "type": "mp4", "url": "http://example.com/tizer.mp4"},
            {"id": 552910, "quality": "480", "type": "mkv", "url": "http://example.com/film.mkv"}
          ],
          "country": [{"id": 1, "title": "امریکا", "image": "https://example.com/c.jpg"}]
        }]
    """.trimIndent()

    @Test
    fun `parses real api payload and maps to domain`() {
        val dto = json.decodeFromString<List<MovieDto>>(payload).single()
        val movie = dto.toDomain()

        assertEquals(36634, movie.id)
        assertEquals("Mr Irrelevant ( نسخه پرده ای )", movie.title)
        assertEquals(2026, movie.year)
        assertEquals(6.0, movie.imdb!!, 0.0)
        assertEquals(listOf("درام", "ورزشی"), movie.genres)
        assertEquals("http://example.com/tizer.mp4", movie.streamUrl)
        assertEquals("https://server-hi-speed-iran.info/uploads/cache/poster_thumb/a.jpg", movie.posterUrl)
    }

    @Test
    fun `missing optional fields keep safe defaults`() {
        val dto = json.decodeFromString<List<MovieDto>>("""[{"id": 1, "title": "Test"}]""").single()
        val movie = dto.toDomain()

        assertNull(movie.year)
        assertNull(movie.imdb)
        assertNull(movie.streamUrl)
        assertEquals(emptyList<String>(), movie.genres)
    }
}

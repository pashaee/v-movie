package com.example.v_movie.data.mapper

import com.example.v_movie.data.remote.dto.EpisodeDto
import com.example.v_movie.data.remote.dto.SeasonDto
import com.example.v_movie.data.remote.dto.SourceDto
import com.example.v_movie.data.repository.movieDto
import com.example.v_movie.data.repository.seasonDto
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.Episode
import com.example.v_movie.domain.model.Season
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeasonMappingTest {

    @Test
    fun `season dto maps episodes and their first playable source`() {
        val season = seasonDto(id = 7, episodeIds = listOf(101, 102)).toDomain()

        assertEquals(7, season.id)
        assertEquals("Season 7", season.title)
        assertEquals(listOf(101, 102), season.episodes.map { it.id })
        assertEquals("Episode 101", season.episodes.first().title)
        assertEquals("http://episode/101", season.episodes.first().streamUrl)
    }

    @Test
    fun `episode without sources has no stream url`() {
        val episode = EpisodeDto(id = 5, title = "Episode 5", sources = emptyList()).toDomain()

        assertNull(episode.streamUrl)
    }

    @Test
    fun `episode skips blank source urls`() {
        val dto = EpisodeDto(
            id = 6,
            title = "Episode 6",
            sources = listOf(
                SourceDto(id = 1, quality = "480", url = "  "),
                SourceDto(id = 2, quality = "720", url = "http://episode/6"),
            ),
        )

        assertEquals("http://episode/6", dto.toDomain().streamUrl)
    }

    @Test
    fun `seasons json cache round trip keeps seasons and episodes`() {
        val seasons = listOf(
            seasonDto(id = 1, episodeIds = listOf(11, 12)).toDomain(),
            Season(id = 2, title = "Season 2", episodes = listOf(Episode(21, "Episode 21", null))),
        )

        val decoded = decodeSeasons(encodeSeasons(seasons))

        assertEquals(seasons, decoded)
    }

    @Test
    fun `broken seasons payload decodes to an empty list`() {
        assertEquals(emptyList<Season>(), decodeSeasons("{not-json"))
    }

    @Test
    fun `movie detail keeps description and every quality source`() {
        val detail = movieDto(id = 5).toDetail()

        assertEquals(5, detail.id)
        assertEquals(CatalogType.MOVIE, detail.type)
        assertEquals("Description 5", detail.description)
        assertEquals(listOf("720", "1080"), detail.sources.map { it.quality })
        assertEquals("http://stream/5", detail.sources.first().url)
    }

    @Test
    fun `search payload serie type maps to series catalog type`() {
        val movie = movieDto(id = 9, type = "serie").toDomain()

        assertEquals(CatalogType.SERIES, movie.type)
    }

    @Test
    fun `season dto list maps every episode`() {
        val dto = SeasonDto(
            id = 3,
            title = "Season 3",
            episodes = listOf(
                EpisodeDto(id = 31, title = "Ep 31", sources = emptyList()),
                EpisodeDto(id = 32, title = "Ep 32", sources = emptyList()),
                EpisodeDto(id = 33, title = "Ep 33", sources = emptyList()),
            ),
        )

        assertEquals(3, dto.toDomain().episodes.size)
    }
}

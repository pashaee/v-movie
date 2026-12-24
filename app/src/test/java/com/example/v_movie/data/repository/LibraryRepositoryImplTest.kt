package com.example.v_movie.data.repository

import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.MediaDetail
import com.example.v_movie.domain.model.WatchProgress
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryRepositoryImplTest {

    private val dao = FakeLibraryDao()
    private val time = FakeTimeSource()
    private val repository = LibraryRepositoryImpl(
        libraryDao = dao,
        ioDispatcher = UnconfinedTestDispatcher(),
        timeSource = time,
    )

    private val detail = MediaDetail(
        id = 10,
        type = CatalogType.MOVIE,
        title = "Film",
        description = null,
        year = 2026,
        imdb = 7.5,
        posterUrl = "poster",
        coverUrl = null,
        genres = emptyList(),
        sources = emptyList(),
    )

    @Test
    fun `adding a favorite stores it and removing clears it`() = runTest {
        repository.setFavorite(detail, favorite = true)

        assertEquals(setOf("movie_10"), dao.favorites.keys)
        assertTrue(repository.observeIsFavorite("movie_10").first())

        repository.setFavorite(detail, favorite = false)

        assertTrue(dao.favorites.isEmpty())
        assertFalse(repository.observeIsFavorite("movie_10").first())
    }

    @Test
    fun `favorites are emitted newest first and keep the series type`() = runTest {
        repository.setFavorite(detail, favorite = true)
        time.current += 1_000
        repository.setFavorite(detail.copy(id = 11, type = CatalogType.SERIES), favorite = true)

        val favorites = repository.observeFavorites().first()

        assertEquals(listOf(11, 10), favorites.map { it.id })
        assertEquals(CatalogType.SERIES, favorites.first().type)
        assertEquals(time.current, favorites.first().addedAt)
    }

    @Test
    fun `saving progress stores position and refreshes updatedAt`() = runTest {
        repository.saveWatchProgress(episodeProgress(positionMs = 60_000))

        val stored = dao.progress.getValue("episode_5")
        assertEquals(time.now(), stored.updatedAt)
        val loaded = repository.getWatchProgress("episode_5")!!
        assertEquals(60_000L, loaded.positionMs)
        assertEquals(CatalogType.SERIES, loaded.type)
        assertEquals(5, loaded.episodeId)
    }

    @Test
    fun `continue watching returns the latest positions within the limit`() = runTest {
        repository.saveWatchProgress(episodeProgress(contentKey = "episode_1", positionMs = 1_000))
        time.current += 5_000
        repository.saveWatchProgress(episodeProgress(contentKey = "episode_2", positionMs = 2_000))
        time.current += 5_000
        repository.saveWatchProgress(episodeProgress(contentKey = "episode_3", positionMs = 3_000))

        val items = repository.observeContinueWatching(limit = 2).first()

        assertEquals(listOf("episode_3", "episode_2"), items.map { it.contentKey })
    }

    @Test
    fun `progress fraction is clamped between zero and one`() {
        assertEquals(0.5f, episodeProgress(positionMs = 5_000).copy(durationMs = 10_000).progressFraction, 0.001f)
        assertEquals(0f, episodeProgress(positionMs = 5_000, durationMs = 0).progressFraction, 0.001f)
    }

    private fun episodeProgress(
        contentKey: String = "episode_5",
        positionMs: Long = 0L,
        durationMs: Long = 600_000L,
    ) = WatchProgress(
        contentKey = contentKey,
        mediaId = 3,
        type = CatalogType.SERIES,
        title = "Series - Episode",
        streamUrl = "http://stream/episode",
        episodeId = 5,
        episodeTitle = "Episode 5",
        positionMs = positionMs,
        durationMs = durationMs,
        updatedAt = 0L,
    )
}

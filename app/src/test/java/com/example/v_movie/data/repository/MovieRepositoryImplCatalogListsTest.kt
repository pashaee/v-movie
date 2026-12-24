package com.example.v_movie.data.repository

import com.example.v_movie.data.local.CacheMetadataEntity
import com.example.v_movie.data.local.CachedGenreEntity
import com.example.v_movie.data.remote.dto.GenreDto
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MovieRepositoryImplCatalogListsTest {

    private val api = FakeApiService()
    private val movieDao = FakeCachedMovieDao()
    private val catalogDao = FakeCachedCatalogDao()
    private val mediaDao = FakeCachedMediaDao()
    private val time = FakeTimeSource()
    private val repository = MovieRepositoryImpl(
        api = api,
        cachedMovieDao = movieDao,
        cachedCatalogDao = catalogDao,
        cachedMediaDao = mediaDao,
        ioDispatcher = UnconfinedTestDispatcher(),
        timeSource = time,
    )

    @Test
    fun `fresh genre cache is served without network call`() = runTest {
        catalogDao.upsertGenres(listOf(CachedGenreEntity(1, "درام", 0), CachedGenreEntity(2, "اکشن", 1)))
        catalogDao.upsertMetadata(CacheMetadataEntity("genres", time.now() - ONE_HOUR_MS))

        val genres = repository.getGenres().getOrThrow()

        assertEquals(listOf("درام", "اکشن"), genres.map { it.title })
        assertEquals(0, api.genresCalls)
    }

    @Test
    fun `stale genre cache triggers network call and refreshes metadata`() = runTest {
        catalogDao.upsertGenres(listOf(CachedGenreEntity(1, "قدیمی", 0)))
        catalogDao.upsertMetadata(CacheMetadataEntity("genres", time.now() - STALE_MS))
        api.genresHandler = { listOf(GenreDto(5, "کمدی")) }

        val genres = repository.getGenres().getOrThrow()

        assertEquals(listOf("کمدی"), genres.map { it.title })
        assertEquals(1, api.genresCalls)
        assertEquals(time.now(), catalogDao.getUpdatedAt("genres"))
    }

    @Test
    fun `force refresh bypasses fresh cache`() = runTest {
        catalogDao.upsertGenres(listOf(CachedGenreEntity(1, "درام", 0)))
        catalogDao.upsertMetadata(CacheMetadataEntity("genres", time.now()))
        api.genresHandler = { listOf(GenreDto(9, "ترسناک")) }

        val genres = repository.getGenres(forceRefresh = true).getOrThrow()

        assertEquals(listOf("ترسناک"), genres.map { it.title })
        assertEquals(1, api.genresCalls)
    }

    @Test
    fun `genre list falls back to cache when network fails`() = runTest {
        api.genresHandler = { throw IOException("offline") }
        catalogDao.upsertGenres(listOf(CachedGenreEntity(1, "درام", 0)))

        val genres = repository.getGenres().getOrThrow()

        assertEquals(listOf("درام"), genres.map { it.title })
        assertTrue(api.genresCalls == 1)
    }

    @Test
    fun `country list is cached after a successful fetch`() = runTest {
        api.countriesHandler = { emptyList() }

        repository.getCountries().getOrThrow()

        assertEquals(1, api.countriesCalls)
        assertEquals(time.now(), catalogDao.getUpdatedAt("countries"))
    }

    private companion object {
        const val ONE_HOUR_MS = 60 * 60 * 1000L
        const val STALE_MS = 25 * 60 * 60 * 1000L
    }
}

package com.example.v_movie.data.repository

import com.example.v_movie.data.local.CacheKeyFactory
import com.example.v_movie.domain.model.CatalogQuery
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.MovieSort
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MovieRepositoryImplTest {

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
    fun `failed insert keeps the previously cached page`() = runTest {
        val query = CatalogQuery(sort = MovieSort.IMDB, page = 0)
        api.moviesHandler = { _, _, _ -> listOf(movieDto(1)) }
        repository.getCatalogPage(query)
        movieDao.failUpsert = true
        api.moviesHandler = { _, _, _ -> listOf(movieDto(2)) }

        val page = repository.getCatalogPage(query).getOrThrow()

        assertEquals(listOf(2), page.movies.map { it.id })
        assertEquals(listOf(1), movieDao.saved(CacheKeyFactory.catalogKey(query)).map { it.id })
    }

    @Test
    fun `search removes duplicate results and keeps the first occurrence`() = runTest {
        api.searchHandler = { listOf(movieDto(1), movieDto(2), movieDto(1), movieDto(1, "serie")) }

        val result = repository.search("movie").getOrThrow()

        assertEquals(
            listOf(CatalogType.MOVIE to 1, CatalogType.MOVIE to 2, CatalogType.SERIES to 1),
            result.map { it.type to it.id },
        )
    }

    @Test
    fun `network success returns fresh page and caches it under the query key`() = runTest {
        api.moviesHandler = { _, _, page -> listOf(movieDto(page * 10 + 1), movieDto(page * 10 + 2)) }
        val query = CatalogQuery(genreId = 3, sort = MovieSort.IMDB, page = 1)

        val page = repository.getCatalogPage(query).getOrThrow()

        assertFalse(page.fromCache)
        assertEquals(listOf(11, 12), page.movies.map { it.id })
        assertEquals("http://stream/11", page.movies.first().streamUrl)
        assertEquals(2, movieDao.saved(CacheKeyFactory.catalogKey(query)).size)
        assertEquals(listOf(Triple(3, "imdb", 1)), api.movieCalls)
    }

    @Test
    fun `selected country routes to the country endpoint`() = runTest {
        api.countryHandler = { _, _, _ -> listOf(movieDto(5)) }
        val query = CatalogQuery(countryId = 9, sort = MovieSort.YEAR, page = 0)

        val page = repository.getCatalogPage(query).getOrThrow()

        assertEquals(listOf(5), page.movies.map { it.id })
        assertEquals(listOf(Triple(9, "year", 0)), api.countryCalls)
        assertTrue(api.movieCalls.isEmpty())
    }

    @Test
    fun `series tab routes to the series endpoint and ignores country`() = runTest {
        api.seriesHandler = { _, _, _ -> emptyList() }

        repository.getCatalogPage(
            CatalogQuery(type = CatalogType.SERIES, genreId = 2, countryId = 7, page = 4),
        )

        assertEquals(listOf(Triple(2, "created", 4)), api.serieCalls)
        assertTrue(api.movieCalls.isEmpty())
        assertTrue(api.countryCalls.isEmpty())
    }

    @Test
    fun `network failure falls back to the cached page`() = runTest {
        val query = CatalogQuery(sort = MovieSort.IMDB, page = 0)
        val key = CacheKeyFactory.catalogKey(query)
        api.moviesHandler = { _, _, _ -> listOf(movieDto(1), movieDto(2)) }
        repository.getCatalogPage(query)

        api.moviesHandler = { _, _, _ -> throw IOException("offline") }
        val page = repository.getCatalogPage(query).getOrThrow()

        assertTrue(page.fromCache)
        assertEquals(listOf(1, 2), page.movies.map { it.id })
        assertEquals(2, movieDao.saved(key).size)
    }

    @Test
    fun `network failure without cache returns failure`() = runTest {
        api.moviesHandler = { _, _, _ -> throw IOException("offline") }

        val result = repository.getCatalogPage(CatalogQuery())

        assertTrue(result.isFailure)
    }

    @Test
    fun `cached page read does not touch the network`() = runTest {
        val query = CatalogQuery(genreId = 1)
        api.moviesHandler = { _, _, _ -> listOf(movieDto(1)) }
        repository.getCatalogPage(query)
        api.movieCalls.clear()

        val cached = repository.getCachedCatalogPage(query)

        assertEquals(listOf(1), cached.map { it.id })
        assertTrue(api.movieCalls.isEmpty())
    }

    @Test
    fun `different filters never share a cache entry`() = runTest {
        api.moviesHandler = { _, _, _ -> listOf(movieDto(1)) }
        repository.getCatalogPage(CatalogQuery(sort = MovieSort.CREATED))
        api.moviesHandler = { _, _, _ -> listOf(movieDto(2)) }
        repository.getCatalogPage(CatalogQuery(sort = MovieSort.IMDB))

        assertEquals(
            listOf(1),
            movieDao.saved(CacheKeyFactory.catalogKey(CatalogQuery(sort = MovieSort.CREATED)))
                .map { it.id },
        )
        assertEquals(
            listOf(2),
            movieDao.saved(CacheKeyFactory.catalogKey(CatalogQuery(sort = MovieSort.IMDB)))
                .map { it.id },
        )
    }

    @Test
    fun `cached detail is served without searching`() = runTest {
        api.moviesHandler = { _, _, _ -> listOf(movieDto(3)) }
        repository.getCatalogPage(CatalogQuery())
        api.searchCalls.clear()

        val detail = repository.getMediaDetail(3, CatalogType.MOVIE)

        assertEquals(3, detail?.id)
        assertTrue(api.searchCalls.isEmpty())
    }

    @Test
    fun `detail missing from the detail cache is recovered through the list cache and search`() =
        runTest {
            api.moviesHandler = { _, _, _ -> listOf(movieDto(7)) }
            repository.getCatalogPage(CatalogQuery())
            // Emulate the LRU prune of the detail cache while the list row is still present.
            mediaDao.media.clear()
            api.searchHandler = { query ->
                if (query == "Movie 7") listOf(movieDto(7)) else emptyList()
            }

            val detail = repository.getMediaDetail(7, CatalogType.MOVIE)

            assertNotNull(detail)
            assertEquals(7, detail?.id)
            assertEquals("http://stream/7", detail?.playableSources?.firstOrNull()?.url)
            assertEquals(listOf("Movie 7"), api.searchCalls)
            assertTrue(mediaDao.media.containsKey("movie_7"))
        }

    @Test
    fun `detail of an item that is neither cached nor searchable stays null`() = runTest {
        api.searchHandler = { listOf(movieDto(99)) }

        assertNull(repository.getMediaDetail(99, CatalogType.MOVIE))
        assertTrue(api.searchCalls.isEmpty())
    }
}

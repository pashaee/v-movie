package com.example.v_movie.data.repository

import com.example.v_movie.core.cache.cacheLimits
import com.example.v_movie.data.local.CacheKeyFactory
import com.example.v_movie.domain.model.CatalogQuery
import com.example.v_movie.domain.model.CatalogType
import com.example.v_movie.domain.model.TvCategory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Low-RAM retention policy: catalog pages and detail entries are pruned to the configured
 * limits (oldest first) and a TV category never caches more than its channel cap.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CacheRetentionTest {

    private val api = FakeApiService()
    private val movieDao = FakeCachedMovieDao()
    private val catalogDao = FakeCachedCatalogDao()
    private val mediaDao = FakeCachedMediaDao()
    private val time = FakeTimeSource()

    private val limits = cacheLimits(lowRam = true).copy(
        maxCatalogPages = 2,
        maxMediaEntries = 2,
        maxChannelsPerCategory = 3,
    )

    private val repository = MovieRepositoryImpl(
        api = api,
        cachedMovieDao = movieDao,
        cachedCatalogDao = catalogDao,
        cachedMediaDao = mediaDao,
        ioDispatcher = UnconfinedTestDispatcher(),
        timeSource = time,
        limits = limits,
    )

    @Test
    fun `oldest catalog pages are pruned beyond the page limit`() = runTest {
        api.moviesHandler = { _, _, page -> listOf(movieDto(page * 10 + 1)) }

        repository.getCatalogPage(CatalogQuery(page = 0))
        repository.getCatalogPage(CatalogQuery(page = 1))
        repository.getCatalogPage(CatalogQuery(page = 2))

        val keys = movieDao.pageKeys()
        assertEquals(2, keys.size)
        assertTrue(keys.contains(CacheKeyFactory.catalogKey(CatalogQuery(page = 1))))
        assertTrue(keys.contains(CacheKeyFactory.catalogKey(CatalogQuery(page = 2))))
    }

    @Test
    fun `detail cache is pruned to the newest entries`() = runTest {
        api.moviesHandler = { _, _, page ->
            listOf(movieDto(page * 10 + 1), movieDto(page * 10 + 2))
        }

        repository.getCatalogPage(CatalogQuery(page = 0))
        time.current += 1_000L
        repository.getCatalogPage(CatalogQuery(page = 1))

        assertEquals(2, mediaDao.media.size)
        assertEquals(
            false,
            mediaDao.media.keys.contains(
                movieKey(CatalogType.MOVIE, 1),
            ),
        )
    }

    @Test
    fun `tv category caps the parsed playlist at the low ram channel limit`() = runTest {
        val playlist = FakePlaylistProvider()
        val channelDao = FakeCachedChannelDao()
        val tvRepository = TvRepositoryImpl(
            api = api,
            playlistProvider = playlist,
            cachedChannelDao = channelDao,
            cachedCatalogDao = catalogDao,
            ioDispatcher = UnconfinedTestDispatcher(),
            timeSource = time,
            limits = limits,
        )
        playlist.handler = { (1..10).map { index -> channel("Channel $index") } }

        val result = tvRepository.getChannels(TvCategory.DOCUMENTARY).getOrThrow()

        // The screen shows exactly the list that fits into the cache, so a restart never shrinks it.
        assertEquals(3, result.channels.size)
        assertEquals(listOf("Channel 1", "Channel 2", "Channel 3"), result.channels.map { it.name })
        assertEquals(listOf(3), playlist.requestedLimits)
        val cached = channelDao.stored(TvCategory.DOCUMENTARY.id)
        assertEquals(3, cached.size)
        assertEquals(listOf("Channel 1", "Channel 2", "Channel 3"), cached.map { it.name })
    }

    private fun movieKey(type: CatalogType, id: Int): String = "${type.apiValue}_$id"
}

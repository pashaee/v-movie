package com.example.v_movie.data.repository

import com.example.v_movie.core.cache.cacheLimits
import com.example.v_movie.data.local.CacheKeyFactory
import com.example.v_movie.data.remote.dto.SearchChannelDto
import com.example.v_movie.domain.model.TvCategory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TvRepositoryImplTest {

    private val api = FakeApiService()
    private val playlist = FakePlaylistProvider()
    private val channelDao = FakeCachedChannelDao()
    private val catalogDao = FakeCachedCatalogDao()
    private val time = FakeTimeSource()
    private val repository = TvRepositoryImpl(
        api = api,
        playlistProvider = playlist,
        cachedChannelDao = channelDao,
        cachedCatalogDao = catalogDao,
        ioDispatcher = UnconfinedTestDispatcher(),
        timeSource = time,
    )

    @Test
    fun `successful download returns fresh channels and caches them under the category`() = runTest {
        playlist.handler = { listOf(channel("One"), channel("Two")) }

        val result = repository.getChannels(TvCategory.PERSIAN).getOrThrow()

        assertTrue(!result.fromCache)
        assertEquals(listOf("One", "Two"), result.channels.map { it.name })
        assertEquals(2, channelDao.stored(TvCategory.PERSIAN.id).size)
        assertEquals(
            time.now(),
            catalogDao.getUpdatedAt(CacheKeyFactory.channelMetaKey(TvCategory.PERSIAN.id)),
        )
    }

    @Test
    fun `failed insert keeps the previously cached channels`() = runTest {
        playlist.handler = { listOf(channel("Old")) }
        repository.getChannels(TvCategory.NEWS)
        channelDao.failUpsert = true
        playlist.handler = { listOf(channel("New")) }

        val result = repository.getChannels(TvCategory.NEWS, forceRefresh = true).getOrThrow()

        assertEquals(listOf("New"), result.channels.map { it.name })
        assertEquals(
            listOf("Old"),
            repository.getCachedChannels(TvCategory.NEWS).map { it.name },
        )
    }

    @Test
    fun `fresh cache is served without downloading the playlist again`() = runTest {
        playlist.handler = { listOf(channel("One")) }
        repository.getChannels(TvCategory.NEWS)
        playlist.calls = 0

        val result = repository.getChannels(TvCategory.NEWS).getOrThrow()

        assertTrue(result.fromCache)
        assertEquals(listOf("One"), result.channels.map { it.name })
        assertEquals(0, playlist.calls)
    }

    @Test
    fun `stale cache triggers a new download`() = runTest {
        playlist.handler = { listOf(channel("Old")) }
        repository.getChannels(TvCategory.SPORTS)
        time.current += STALE_MS
        playlist.handler = { listOf(channel("New")) }

        val result = repository.getChannels(TvCategory.SPORTS).getOrThrow()

        assertTrue(!result.fromCache)
        assertEquals(listOf("New"), result.channels.map { it.name })
        assertEquals(2, playlist.calls)
    }

    @Test
    fun `force refresh bypasses the fresh cache`() = runTest {
        playlist.handler = { listOf(channel("One")) }
        repository.getChannels(TvCategory.MUSIC)
        playlist.handler = { listOf(channel("Two")) }

        val result = repository.getChannels(TvCategory.MUSIC, forceRefresh = true).getOrThrow()

        assertEquals(listOf("Two"), result.channels.map { it.name })
        assertEquals(2, playlist.calls)
    }

    @Test
    fun `download failure falls back to cached channels of the same category`() = runTest {
        playlist.handler = { listOf(channel("Cached")) }
        repository.getChannels(TvCategory.MOVIES)
        playlist.handler = { throw IOException("playlist unreachable") }

        val result = repository.getChannels(TvCategory.MOVIES, forceRefresh = true).getOrThrow()

        assertTrue(result.fromCache)
        assertEquals(listOf("Cached"), result.channels.map { it.name })
    }

    @Test
    fun `failure without cache returns failure`() = runTest {
        playlist.handler = { throw IOException("offline") }

        assertTrue(repository.getChannels(TvCategory.KIDS).isFailure)
    }

    @Test
    fun `empty playlist is treated as a failure and keeps cache`() = runTest {
        playlist.handler = { listOf(channel("Cached")) }
        repository.getChannels(TvCategory.ENTERTAINMENT)
        playlist.handler = { emptyList() }

        val result =
            repository.getChannels(TvCategory.ENTERTAINMENT, forceRefresh = true).getOrThrow()

        assertTrue(result.fromCache)
        assertEquals(1, result.channels.size)
    }

    @Test
    fun `cached channels read never touches the network`() = runTest {
        playlist.handler = { listOf(channel("One")) }
        repository.getChannels(TvCategory.IRIB)
        playlist.calls = 0

        val cached = repository.getCachedChannels(TvCategory.IRIB)

        assertEquals(listOf("One"), cached.map { it.name })
        assertEquals(0, playlist.calls)
    }

    @Test
    fun `every category downloads its own playlist and isolates its cache`() = runTest {
        playlist.handler = { url -> listOf(channel("Channel for $url", streamUrl = url)) }

        TvCategory.ordered.forEach { category ->
            val result = repository.getChannels(category).getOrThrow()
            assertTrue(!result.fromCache)
            assertEquals(listOf(category.playlistUrl), result.channels.map { it.streamUrl })
        }

        assertEquals(TvCategory.ordered.map { it.playlistUrl }, playlist.requestedUrls)
        TvCategory.ordered.forEach { category ->
            assertEquals(
                listOf(category.playlistUrl),
                channelDao.stored(category.id).map { it.streamUrl },
            )
            assertEquals(
                time.now(),
                catalogDao.getUpdatedAt(CacheKeyFactory.channelMetaKey(category.id)),
            )
        }
        val metaKeys = TvCategory.ordered.map { CacheKeyFactory.channelMetaKey(it.id) }.toSet()
        assertEquals(9, metaKeys.size)
    }

    @Test
    fun `failed download of one category never serves another category cache`() = runTest {
        playlist.handler = { url ->
            if (url == TvCategory.PERSIAN.playlistUrl) listOf(channel("Persian")) else emptyList()
        }
        repository.getChannels(TvCategory.PERSIAN).getOrThrow()

        playlist.handler = { throw IOException("offline") }
        assertTrue(repository.getChannels(TvCategory.NEWS).isFailure)

        val persian = repository.getCachedChannels(TvCategory.PERSIAN)
        val news = repository.getCachedChannels(TvCategory.NEWS)
        assertEquals(listOf("Persian"), persian.map { it.name })
        assertTrue(news.isEmpty())
        assertNotEquals(
            CacheKeyFactory.channelMetaKey(TvCategory.PERSIAN.id),
            CacheKeyFactory.channelMetaKey(TvCategory.NEWS.id),
        )
    }

    @Test
    fun `search channels maps api channels and drops incomplete entries`() = runTest {
        api.searchChannelsHandler = { query ->
            listOf(
                SearchChannelDto(
                    id = 1,
                    title = "IRIB $query",
                    url = "http://iptv.example/irib.m3u8",
                    logo = "http://logo/irib.png",
                    category = "News",
                ),
                SearchChannelDto(id = 2, title = "No URL"),
                SearchChannelDto(id = 3, url = "http://iptv.example/nameless.m3u8"),
                SearchChannelDto(id = 4, name = "Alt Name", stream = "http://iptv.example/alt.m3u8"),
            )
        }

        val channels = repository.searchChannels("varzesh").getOrThrow()

        assertEquals(2, channels.size)
        val first = channels.first()
        assertEquals("IRIB varzesh", first.name)
        assertEquals("http://iptv.example/irib.m3u8", first.streamUrl)
        assertEquals("http://logo/irib.png", first.logoUrl)
        assertEquals("News", first.group)
        assertEquals("search", first.source.apiValue)
        assertEquals("http://iptv.example/alt.m3u8", channels.last().streamUrl)
        assertEquals(listOf("varzesh"), api.searchCalls)
    }

    @Test
    fun `blank search query does not call the api`() = runTest {
        val result = repository.searchChannels("   ")

        assertEquals(emptyList<String>(), result.getOrThrow().map { it.name })
        assertTrue(api.searchCalls.isEmpty())
    }

    @Test
    fun `search failure is propagated`() = runTest {
        api.searchChannelsHandler = { throw IOException("offline") }

        assertTrue(repository.searchChannels("news").isFailure)
    }

    @Test
    fun `playlist parsing is capped by the cache channel limit so a restart keeps the same list`() =
        runTest {
            val limits = cacheLimits(lowRam = true)
            val cappedPlaylist = FakePlaylistProvider()
            val cappedChannelDao = FakeCachedChannelDao()
            val cappedRepository = TvRepositoryImpl(
                api = api,
                playlistProvider = cappedPlaylist,
                cachedChannelDao = cappedChannelDao,
                cachedCatalogDao = catalogDao,
                ioDispatcher = UnconfinedTestDispatcher(),
                timeSource = time,
                limits = limits,
            )
            val playlistSize = limits.maxChannelsPerCategory + 5
            cappedPlaylist.handler = { range ->
                (1..playlistSize).map { index -> channel("Channel $index") }
            }

            val downloaded = cappedRepository.getChannels(TvCategory.NEWS).getOrThrow()
            val afterRestart = cappedRepository.getChannels(TvCategory.NEWS).getOrThrow()

            assertEquals(listOf(limits.maxChannelsPerCategory), cappedPlaylist.requestedLimits)
            assertEquals(limits.maxChannelsPerCategory, downloaded.channels.size)
            assertTrue(!downloaded.fromCache)
            assertTrue(afterRestart.fromCache)
            assertEquals(downloaded.channels.map { it.name }, afterRestart.channels.map { it.name })
            assertEquals(
                limits.maxChannelsPerCategory,
                cappedChannelDao.stored(TvCategory.NEWS.id).size,
            )
        }

    private companion object {
        const val STALE_MS = 25 * 60 * 60 * 1000L
    }
}

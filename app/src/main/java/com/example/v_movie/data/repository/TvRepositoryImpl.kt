package com.example.v_movie.data.repository

import com.example.v_movie.core.cache.CacheLimits
import com.example.v_movie.core.cache.cacheLimits
import com.example.v_movie.core.di.IoDispatcher
import com.example.v_movie.core.time.TimeSource
import com.example.v_movie.data.local.CacheKeyFactory
import com.example.v_movie.data.local.CacheMetadataEntity
import com.example.v_movie.data.local.CachedCatalogDao
import com.example.v_movie.data.local.CachedChannelDao
import com.example.v_movie.data.mapper.toDomain
import com.example.v_movie.data.mapper.toEntity
import com.example.v_movie.data.remote.ApiService
import com.example.v_movie.data.remote.PlaylistProvider
import com.example.v_movie.domain.model.Channel
import com.example.v_movie.domain.model.ChannelList
import com.example.v_movie.domain.model.TvCategory
import com.example.v_movie.domain.repository.TvRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Live TV channels:
 * - every [TvCategory] has its own playlist: its channels are cached in Room under the
 *   category id and its TTL metadata under a unique key, so categories never mix,
 * - a fresh cache is served without touching the network and a failed download/parse falls
 *   back to the cached copy of the same category,
 * - search channels come from the existing API `channels` array.
 */
@Singleton
class TvRepositoryImpl @Inject constructor(
    private val api: ApiService,
    private val playlistProvider: PlaylistProvider,
    private val cachedChannelDao: CachedChannelDao,
    private val cachedCatalogDao: CachedCatalogDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource,
    private val limits: CacheLimits = cacheLimits(lowRam = false),
) : TvRepository {

    override suspend fun getChannels(
        category: TvCategory,
        forceRefresh: Boolean,
    ): Result<ChannelList> = withContext(ioDispatcher) {
        val metaKey = CacheKeyFactory.channelMetaKey(category.id)
        val cached = readCachedChannels(category)
        if (!forceRefresh && cached.isNotEmpty() && isFresh(metaKey)) {
            return@withContext Result.success(ChannelList(channels = cached, fromCache = true))
        }
        try {
            // The parser stops at the same cap the cache keeps, so the channel list never
            // shrinks after a restart and an oversized playlist is never parsed in full.
            val remote = playlistProvider.fetchChannels(
                playlistUrl = category.playlistUrl,
                maxChannels = limits.maxChannelsPerCategory,
            )
            if (remote.isEmpty()) throw IOException("Playlist is empty")
            cacheChannels(category, remote, metaKey)
            Result.success(ChannelList(channels = remote, fromCache = false))
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            if (cached.isNotEmpty()) {
                Result.success(ChannelList(channels = cached, fromCache = true))
            } else {
                Result.failure(error)
            }
        }
    }

    override suspend fun getCachedChannels(category: TvCategory): List<Channel> =
        withContext(ioDispatcher) {
            readCachedChannels(category)
        }

    override suspend fun searchChannels(query: String): Result<List<Channel>> =
        withContext(ioDispatcher) {
            if (query.isBlank()) return@withContext Result.success(emptyList())
            try {
                val channels = api.search(query).channels.mapNotNull { it.toDomain() }
                Result.success(channels)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                Result.failure(error)
            }
        }

    private suspend fun readCachedChannels(category: TvCategory): List<Channel> = runCatching {
        cachedChannelDao.getByCategory(category.id).map { it.toDomain() }
    }.getOrDefault(emptyList())

    private suspend fun isFresh(metaKey: String): Boolean {
        val updatedAt = runCatching { cachedCatalogDao.getUpdatedAt(metaKey) }.getOrNull()
            ?: return false
        return timeSource.now() - updatedAt <= CHANNELS_TTL_MS
    }

    private suspend fun cacheChannels(
        category: TvCategory,
        channels: List<Channel>,
        metaKey: String,
    ) {
        runCatching {
            cachedChannelDao.clearByCategory(category.id)
            cachedChannelDao.upsertAll(
                channels
                    .take(limits.maxChannelsPerCategory)
                    .mapIndexed { index, channel -> channel.toEntity(category.id, index) },
            )
            cachedCatalogDao.upsertMetadata(CacheMetadataEntity(metaKey, timeSource.now()))
        }
    }

    private companion object {
        const val CHANNELS_TTL_MS = 24 * 60 * 60 * 1000L
    }
}

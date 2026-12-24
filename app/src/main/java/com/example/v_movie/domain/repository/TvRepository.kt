package com.example.v_movie.domain.repository

import com.example.v_movie.domain.model.Channel
import com.example.v_movie.domain.model.ChannelList
import com.example.v_movie.domain.model.TvCategory

/**
 * Live TV channels: M3U playlists (one per category, cached in Room with a per-category TTL)
 * and API search results.
 */
interface TvRepository {

    /**
     * Cache-first channel list of [category]. A fresh cache (< TTL) is served without touching
     * the network; network/parse failures fall back to the cached copy of the same category.
     */
    suspend fun getChannels(
        category: TvCategory,
        forceRefresh: Boolean = false,
    ): Result<ChannelList>

    /**
     * Cache-only read of one category, used to paint the list instantly on weak connections.
     */
    suspend fun getCachedChannels(category: TvCategory): List<Channel>

    /**
     * Channels returned by the API search endpoint (`channels` array).
     */
    suspend fun searchChannels(query: String): Result<List<Channel>>
}

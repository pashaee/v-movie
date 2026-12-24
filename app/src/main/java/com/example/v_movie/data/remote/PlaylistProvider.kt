package com.example.v_movie.data.remote

import com.example.v_movie.data.parser.M3uPlaylistParser
import com.example.v_movie.domain.model.Channel

/**
 * Abstraction over the M3U playlist download + parse so the repository stays testable
 * and the streaming parser implementation can be swapped.
 */
interface PlaylistProvider {

    /**
     * Downloads and parses one M3U playlist ([playlistUrl] belongs to a TV category).
     *
     * [maxChannels] is forwarded to the streaming parser so parsing stops at the same cap the
     * Room cache keeps (`CacheLimits.maxChannelsPerCategory`): the list shown on screen is then
     * exactly the list that survives a restart, and a huge playlist is never fully parsed.
     */
    suspend fun fetchChannels(
        playlistUrl: String,
        maxChannels: Int = M3uPlaylistParser.DEFAULT_MAX_CHANNELS,
    ): List<Channel>
}

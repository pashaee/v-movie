package com.example.v_movie.data.remote

import com.example.v_movie.domain.model.Channel

/**
 * Abstraction over the M3U playlist download + parse so the repository stays testable
 * and the streaming parser implementation can be swapped.
 */
interface PlaylistProvider {

    /** Downloads and parses one M3U playlist ([playlistUrl] belongs to a TV category). */
    suspend fun fetchChannels(playlistUrl: String): List<Channel>
}

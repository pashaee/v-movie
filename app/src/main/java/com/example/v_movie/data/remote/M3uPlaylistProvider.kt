package com.example.v_movie.data.remote

import com.example.v_movie.core.di.IoDispatcher
import com.example.v_movie.core.di.PlaylistHttpClient
import com.example.v_movie.data.parser.M3uPlaylistParser
import com.example.v_movie.domain.model.Channel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import javax.inject.Inject

/**
 * Downloads one of the public M3U playlists (selected category) and streams it straight
 * into [M3uPlaylistParser] (no full-body String is ever created).
 */
class M3uPlaylistProvider @Inject constructor(
    @PlaylistHttpClient private val client: OkHttpClient,
    private val parser: M3uPlaylistParser,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : PlaylistProvider {

    override suspend fun fetchChannels(playlistUrl: String, maxChannels: Int): List<Channel> =
        withContext(ioDispatcher) {
            val request = Request.Builder().url(playlistUrl).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Playlist HTTP ${response.code}")
                }
                response.body.byteStream().use { stream ->
                    parser.parse(stream, maxChannels = maxChannels)
                }
            }
        }
}

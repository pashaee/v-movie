package com.example.v_movie.data.remote

import com.example.v_movie.core.di.IoDispatcher
import com.example.v_movie.core.di.PlaylistHttpClient
import com.example.v_movie.data.parser.M3uPlaylistParser
import com.example.v_movie.domain.model.Channel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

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
            download(client.newCall(request), maxChannels)
        }

    /**
     * Runs [call] so that cancelling the coroutine cancels the HTTP call at once, including
     * while the body is still being read and parsed (on the OkHttp thread).
     */
    private suspend fun download(call: Call, maxChannels: Int): List<Channel> =
        suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    // `continuation.isActive` (not `call.isCanceled()`) tells our own
                    // cancellation apart from a `callTimeout`, which also cancels the call but
                    // is a network error the repository must answer with its cache.
                    override fun onFailure(call: Call, e: IOException) {
                        if (continuation.isActive) continuation.resumeWithException(e)
                    }

                    override fun onResponse(call: Call, response: Response) {
                        response.use {
                            if (!continuation.isActive) return
                            runCatching { read(it, maxChannels) }.fold(
                                onSuccess = { channels -> continuation.resume(channels) },
                                onFailure = { error -> continuation.resumeWithException(error) },
                            )
                        }
                    }
                },
            )
        }

    private fun read(response: Response, maxChannels: Int): List<Channel> {
        if (!response.isSuccessful) {
            throw IOException("Playlist HTTP ${response.code}")
        }
        return response.body.byteStream().use { stream ->
            parser.parse(stream, maxChannels = maxChannels)
        }
    }
}

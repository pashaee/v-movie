package com.example.v_movie.data.remote

import com.example.v_movie.data.parser.M3uPlaylistParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.Call
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class M3uPlaylistProviderTest {

    private val started = CountDownLatch(1)
    private val call = AtomicReference<Call>()

    /** A server that never answers: blocks until the call is cancelled. No network is used. */
    private val hanging = Interceptor { chain ->
        call.set(chain.call())
        started.countDown()
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (!chain.call().isCanceled() && System.nanoTime() < deadline) Thread.sleep(5)
        throw IOException("Canceled")
    }

    private fun provider(client: OkHttpClient) =
        M3uPlaylistProvider(client, M3uPlaylistParser(), Dispatchers.IO)

    @Test
    fun `cancelling the coroutine cancels the call and never resumes it`() = runBlocking {
        val provider = provider(OkHttpClient.Builder().addInterceptor(hanging).build())
        // Stays null unless a value or a network error is delivered to the coroutine.
        var delivered: String? = null
        val job = launch(Dispatchers.Default) {
            try {
                provider.fetchChannels("http://playlist.invalid/list.m3u", 10)
                delivered = "value"
            } catch (_: IOException) {
                delivered = "error"
            }
        }
        assertTrue(started.await(5, TimeUnit.SECONDS))

        job.cancelAndJoin()

        assertTrue(call.get().isCanceled())
        assertTrue(job.isCancelled)
        assertNull(delivered)
    }

    @Test
    fun `a call timeout stays a network error and is not a cancellation`() = runBlocking {
        val client = OkHttpClient.Builder()
            .addInterceptor(hanging)
            .callTimeout(200, TimeUnit.MILLISECONDS)
            .build()

        val error = runCatching {
            provider(client).fetchChannels("http://playlist.invalid/list.m3u", 10)
        }.exceptionOrNull()

        assertTrue("expected IOException but was $error", error is IOException)
        assertFalse(error is kotlinx.coroutines.CancellationException)
    }
}

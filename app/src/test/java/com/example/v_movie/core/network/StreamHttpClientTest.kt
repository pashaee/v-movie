package com.example.v_movie.core.network

import okhttp3.Dns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

/**
 * Guards the wiring of the player HTTP client: it must resolve through the shared in-app DNS
 * cache and retry a dropped GET, but it must never carry the API failover interceptor (which
 * would rewrite media URLs to the API servers).
 */
class StreamHttpClientTest {

    private val fakeDns = Dns { hostname ->
        listOf(InetAddress.getByAddress(hostname, byteArrayOf(127, 0, 0, 1)))
    }

    @Test
    fun `stream client resolves every host through the shared dns cache`() {
        val client = StreamHttpClients.create(fakeDns)

        assertSame(fakeDns, client.dns)
    }

    @Test
    fun `stream client keeps one call open for the whole stream without a call timeout`() {
        val client = StreamHttpClients.create(fakeDns)

        assertEquals(0, client.callTimeoutMillis)
        assertEquals(
            StreamHttpClients.CONNECT_TIMEOUT_SECONDS * 1_000L,
            client.connectTimeoutMillis.toLong(),
        )
        assertEquals(
            StreamHttpClients.READ_TIMEOUT_SECONDS * 1_000L,
            client.readTimeoutMillis.toLong(),
        )
    }

    @Test
    fun `stream client retries a dropped get request once`() {
        val client = StreamHttpClients.create(fakeDns)

        val retry = client.interceptors.filterIsInstance<RetryInterceptor>()
        assertEquals(1, retry.size)
        assertEquals(RetryPolicy(maxAttempts = 2, backoffMs = StreamHttpClients.RETRY_BACKOFF_MS), retry.first().policy)
    }

    @Test
    fun `stream client never carries the api failover interceptor`() {
        val client = StreamHttpClients.create(fakeDns)

        assertFalse(client.interceptors.any { interceptor -> interceptor is FailoverInterceptor })
    }

    @Test
    fun `stream client follows redirects to the final media url`() {
        val client = StreamHttpClients.create(fakeDns)

        assertTrue(client.followRedirects)
        assertTrue(client.followSslRedirects)
        assertTrue(client.retryOnConnectionFailure)
    }
}

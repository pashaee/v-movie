package com.example.v_movie.core.network

import okhttp3.Dns
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * OkHttp client of media playback (VOD, HLS and live IPTV), injected as `@StreamHttpClient`
 * and handed to Media3 by `PlayerFactory.createMediaSourceFactory`.
 *
 * - Every stream host is resolved through the shared [Dns] (the in-app [CachedDns] on top of
 *   `1.1.1.1` -> `8.8.8.8` -> [Dns.SYSTEM]), so playback follows the same DNS layer as the API,
 *   the M3U playlists and the Coil images instead of the system resolver.
 * - A dropped GET is retried once with the same short backoff as the playlist client.
 * - It deliberately has **no** [FailoverInterceptor]: that interceptor rewrites scheme, host and
 *   port to the API servers, which would break every media URL.
 * - It sets **no** call timeout: a live stream keeps one HTTP call open for the whole session
 *   (Media3's own error handling decides when to reconnect); only connect and read are bounded.
 *
 * Pure JVM (no Android APIs) so the wiring is covered by a JVM unit test.
 */
object StreamHttpClients {

    const val CONNECT_TIMEOUT_SECONDS = 10L
    const val READ_TIMEOUT_SECONDS = 30L
    const val RETRY_BACKOFF_MS = 300L

    fun create(dns: Dns): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .dns(dns)
        .addInterceptor(RetryInterceptor(RetryPolicy(backoffMs = RETRY_BACKOFF_MS)))
        .build()
}

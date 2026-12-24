package com.example.v_movie.core.network

import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLongArray

/**
 * Replays the request on the next API host when the current one fails
 * (timeout, DNS/connection error, HTTP 5xx or 429).
 *
 * All configured hosts share the same `/api/` path prefix, so only
 * scheme/host/port are swapped. The last successful host becomes sticky
 * and a host that just failed is put on a cooldown, so pagination/refresh
 * calls don't pay the same failing timeout repeatedly.
 */
class FailoverInterceptor(
    private val baseUrls: List<HttpUrl>,
    private val timeSource: () -> Long = System::currentTimeMillis,
) : Interceptor {

    private val activeIndex = AtomicInteger(0)
    private val cooldownUntil = AtomicLongArray(baseUrls.size)

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val order = serverOrder()
        var lastError: IOException? = null

        for (index in order) {
            val candidate = original.newBuilder()
                .url(original.url.withServer(baseUrls[index]))
                .build()
            try {
                val response = chain.proceed(candidate)
                if (response.isSuccessful || !response.isRetryable()) {
                    markHealthy(index)
                    return response
                }
                response.close()
                markFailed(index)
                lastError = IOException("Server ${baseUrls[index]} returned HTTP ${response.code}")
            } catch (error: IOException) {
                if (chain.call().isCanceled()) throw error
                markFailed(index)
                lastError = error
            }
        }

        throw lastError ?: IOException("All API servers failed")
    }

    /**
     * Sticky server first, then the remaining healthy hosts, and hosts in cooldown last.
     */
    private fun serverOrder(): List<Int> {
        val start = activeIndex.get()
        val now = timeSource()
        val rotated = baseUrls.indices.map { (start + it) % baseUrls.size }
        val (healthy, cooling) = rotated.partition { cooldownUntil.get(it) <= now }
        return healthy + cooling
    }

    private fun markHealthy(index: Int) {
        activeIndex.set(index)
        cooldownUntil.set(index, 0L)
    }

    private fun markFailed(index: Int) {
        cooldownUntil.set(index, timeSource() + FAILURE_COOLDOWN_MS)
    }

    private fun Response.isRetryable(): Boolean = code >= 500 || code == 429

    private fun HttpUrl.withServer(server: HttpUrl): HttpUrl = newBuilder()
        .scheme(server.scheme)
        .host(server.host)
        .port(server.port)
        .build()

    private companion object {
        const val FAILURE_COOLDOWN_MS = 60_000L
    }
}


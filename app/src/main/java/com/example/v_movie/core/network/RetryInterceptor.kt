package com.example.v_movie.core.network

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Light retry interceptor for GET requests (playlists and channel logos): replays the same
 * request once on a transient connection error or retryable HTTP code, with a short pause.
 * Requests are never retried when the call was cancelled or the method is not idempotent.
 */
class RetryInterceptor(
    internal val policy: RetryPolicy = RetryPolicy(),
    private val sleeper: (Long) -> Unit = { millis -> Thread.sleep(millis) },
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.method != "GET") return chain.proceed(request)

        var attempt = 1
        while (true) {
            try {
                val response = chain.proceed(request)
                if (!policy.shouldRetry(attempt, response.code)) return response
                response.close()
            } catch (error: IOException) {
                if (chain.call().isCanceled() || !policy.shouldRetry(attempt)) throw error
            }
            attempt += 1
            backoff(policy.backoffMs)
        }
    }

    private fun backoff(millis: Long) {
        if (millis <= 0L) return
        runCatching { sleeper(millis) }
    }
}

package com.example.v_movie.core.network

/**
 * Controlled retry policy of the in-app HTTP clients (never touches OS/Wi-Fi settings):
 * only a couple of attempts with a short pause, and only for transient failures
 * (connection/timeout errors or retryable HTTP codes).
 */
data class RetryPolicy(
    val maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,
    val backoffMs: Long = DEFAULT_BACKOFF_MS,
    val retryableHttpCodes: Set<Int> = DEFAULT_RETRYABLE_CODES,
) {
    /** [attempt] is 1-based: the first try is 1, the first retry is 2. */
    fun shouldRetry(attempt: Int, httpCode: Int? = null): Boolean {
        if (attempt >= maxAttempts) return false
        return httpCode == null || httpCode in retryableHttpCodes
    }

    companion object {
        const val DEFAULT_MAX_ATTEMPTS = 2
        const val DEFAULT_BACKOFF_MS = 250L
        val DEFAULT_RETRYABLE_CODES: Set<Int> = setOf(408, 429, 500, 502, 503, 504)
    }
}

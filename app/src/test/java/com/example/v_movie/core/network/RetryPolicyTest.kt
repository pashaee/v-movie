package com.example.v_movie.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetryPolicyTest {

    @Test
    fun `retries connection errors only while attempts remain`() {
        val policy = RetryPolicy(maxAttempts = 2)

        assertTrue(policy.shouldRetry(attempt = 1))
        assertFalse(policy.shouldRetry(attempt = 2))
    }

    @Test
    fun `retries only transient http codes`() {
        val policy = RetryPolicy(maxAttempts = 2)

        assertTrue(policy.shouldRetry(attempt = 1, httpCode = 503))
        assertTrue(policy.shouldRetry(attempt = 1, httpCode = 429))
        assertFalse(policy.shouldRetry(attempt = 1, httpCode = 404))
        assertFalse(policy.shouldRetry(attempt = 1, httpCode = 200))
        assertFalse(policy.shouldRetry(attempt = 2, httpCode = 503))
    }

    @Test
    fun `default policy stays light`() {
        val policy = RetryPolicy()

        assertEquals(2, policy.maxAttempts)
        assertTrue(policy.backoffMs in 1..1_000)
        assertTrue(policy.retryableHttpCodes.containsAll(setOf(429, 502, 503, 504)))
    }
}

package com.example.v_movie.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageUrlFallbackTest {

    private val hosts = listOf("primary.example", "backup1.example", "backup2.example")

    @Test
    fun `api host image is retried on the other api hosts keeping path and query`() {
        val candidates = ImageUrlFallback.candidates(
            "https://primary.example/uploads/cache/poster.jpg?w=300",
            hosts,
        )

        assertEquals(
            listOf(
                "https://backup1.example/uploads/cache/poster.jpg?w=300",
                "https://backup2.example/uploads/cache/poster.jpg?w=300",
            ),
            candidates,
        )
    }

    @Test
    fun `already failed backup host only retries the remaining hosts`() {
        val candidates = ImageUrlFallback.candidates(
            "https://backup1.example/uploads/poster.jpg",
            hosts,
        )

        assertEquals(
            listOf(
                "https://primary.example/uploads/poster.jpg",
                "https://backup2.example/uploads/poster.jpg",
            ),
            candidates,
        )
    }

    @Test
    fun `third party host images have no fallback candidates`() {
        assertTrue(
            ImageUrlFallback.candidates("https://cdn.other.example/logo.png", hosts).isEmpty(),
        )
    }

    @Test
    fun `blank or invalid urls have no fallback candidates`() {
        assertTrue(ImageUrlFallback.candidates(null, hosts).isEmpty())
        assertTrue(ImageUrlFallback.candidates("   ", hosts).isEmpty())
        assertTrue(ImageUrlFallback.candidates("not a url", hosts).isEmpty())
    }

    @Test
    fun `empty host list disables the fallback`() {
        assertTrue(
            ImageUrlFallback.candidates("https://primary.example/a.jpg", emptyList()).isEmpty(),
        )
    }

    @Test
    fun `hosts in cooldown are offered after the healthy ones`() {
        val health = HostHealth(now = { 1_000L }, cooldownMs = 60_000L)
        health.markFailed("backup1.example")

        val candidates = ImageUrlFallback.candidates(
            "https://primary.example/uploads/poster.jpg",
            hosts,
            health,
        )

        assertEquals(
            listOf(
                "https://backup2.example/uploads/poster.jpg",
                "https://backup1.example/uploads/poster.jpg",
            ),
            candidates,
        )
    }
}

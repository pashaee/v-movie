package com.example.v_movie.core.cache

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CacheLimitsTest {

    @Test
    fun `low ram limits are always tighter than the default limits`() {
        val lowRam = cacheLimits(lowRam = true)
        val normal = cacheLimits(lowRam = false)

        assertTrue(lowRam.maxCatalogPages < normal.maxCatalogPages)
        assertTrue(lowRam.maxMediaEntries < normal.maxMediaEntries)
        assertTrue(lowRam.maxChannelsPerCategory < normal.maxChannelsPerCategory)
        assertTrue(lowRam.maxTempBytes < normal.maxTempBytes)
        assertTrue(lowRam.maxTempAgeMs < normal.maxTempAgeMs)
    }

    @Test
    fun `limits keep a sane minimum so the cache is still useful`() {
        val lowRam = cacheLimits(lowRam = true)

        assertTrue(lowRam.maxCatalogPages >= 4)
        assertTrue(lowRam.maxMediaEntries >= 100)
        assertTrue(lowRam.maxChannelsPerCategory >= 100)
        assertTrue(lowRam.maxTempBytes >= 32L * 1024 * 1024)
    }
}

class CacheJanitorTest {

    private val limits = CacheLimits(
        maxCatalogPages = 4,
        maxMediaEntries = 10,
        maxChannelsPerCategory = 10,
        maxTempBytes = 100L,
        maxTempAgeMs = 1_000L,
    )

    @Test
    fun `files older than the age limit are dropped`() {
        val entries = listOf(
            TempFileEntry("old.bin", sizeBytes = 10L, lastModifiedMs = 1_000L),
            TempFileEntry("fresh.bin", sizeBytes = 10L, lastModifiedMs = 9_900L),
        )

        assertEquals(listOf("old.bin"), CacheJanitor.selectForDeletion(entries, now = 10_000L, limits = limits))
    }

    @Test
    fun `oldest files are removed until the size budget is met`() {
        val entries = listOf(
            TempFileEntry("a.bin", sizeBytes = 40L, lastModifiedMs = 9_100L),
            TempFileEntry("b.bin", sizeBytes = 40L, lastModifiedMs = 9_300L),
            TempFileEntry("c.bin", sizeBytes = 40L, lastModifiedMs = 9_500L),
        )

        val deleted = CacheJanitor.selectForDeletion(entries, now = 10_000L, limits = limits)

        // 120 bytes > 100 budget: only the oldest file has to go (80 bytes remain).
        assertEquals(listOf("a.bin"), deleted)
        assertEquals(
            listOf("a.bin", "b.bin"),
            CacheJanitor.selectForDeletion(entries, now = 10_000L, limits = limits.copy(maxTempBytes = 50)),
        )
    }

    @Test
    fun `nothing is deleted when everything fits`() {
        val entries = listOf(
            TempFileEntry("a.bin", sizeBytes = 40L, lastModifiedMs = 9_500L),
            TempFileEntry("b.bin", sizeBytes = 40L, lastModifiedMs = 9_600L),
        )

        assertTrue(CacheJanitor.selectForDeletion(entries, now = 10_000L, limits = limits).isEmpty())
    }
}

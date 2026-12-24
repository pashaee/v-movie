package com.example.v_movie.core.image

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageLoaderConfigTest {

    @Test
    fun `normal devices keep the 15 percent memory cache and 64 MB disk cache`() {
        val config = imageLoaderConfig(lowRam = false)

        assertEquals(0.15, config.memoryCachePercent, 0.0001)
        assertEquals(64L * 1024 * 1024, config.diskCacheBytes)
        assertEquals(ImagePixelFormat.ARGB_8888, config.pixelFormat)
        assertTrue(config.crossfade)
    }

    @Test
    fun `low ram devices use rgb_565 and smaller caches without crossfade`() {
        val config = imageLoaderConfig(lowRam = true)

        assertEquals(0.08, config.memoryCachePercent, 0.0001)
        assertEquals(48L * 1024 * 1024, config.diskCacheBytes)
        assertEquals(ImagePixelFormat.RGB_565, config.pixelFormat)
        assertFalse(config.crossfade)
    }

    @Test
    fun `low ram profile never exceeds the default cache sizes`() {
        val lowRam = imageLoaderConfig(lowRam = true)
        val normal = imageLoaderConfig(lowRam = false)

        assertTrue(lowRam.memoryCachePercent < normal.memoryCachePercent)
        assertTrue(lowRam.diskCacheBytes < normal.diskCacheBytes)
    }
}

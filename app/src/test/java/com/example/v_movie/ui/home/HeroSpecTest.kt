package com.example.v_movie.ui.home

import com.example.v_movie.core.device.DeviceType
import com.example.v_movie.core.image.ImagePixelFormat
import com.example.v_movie.core.image.imageLoaderConfig
import com.example.v_movie.domain.model.Movie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HeroSpecTest {

    @Test
    fun `split hero keeps poster ratio 2 by 3 and balanced frame ratios`() {
        assertEquals(2f / 3f, HeroSpec.POSTER_ASPECT_RATIO, 0.0001f)

        val phone = HeroSpec.forDevice(DeviceType.PHONE)
        val tablet = HeroSpec.forDevice(DeviceType.TABLET)
        val tv = HeroSpec.forDevice(DeviceType.TV)

        assertEquals(4f / 3f, phone.aspectRatio, 0.001f)
        assertEquals(16f / 9f, tablet.aspectRatio, 0.001f)
        assertEquals(16f / 9f, tv.aspectRatio, 0.001f)
        DeviceType.values().forEach { device ->
            val spec = HeroSpec.forDevice(device)
            assertTrue("$device hero must stay landscape", spec.aspectRatio > 1.2f)
            assertTrue(spec.minHeightDp < spec.maxHeightDp)
        }
    }

    @Test
    fun `phone hero height stays inside 190 to 260 dp`() {
        val spec = HeroSpec.forDevice(DeviceType.PHONE)

        // 360dp phone minus the 2 x 12dp pager padding = 336dp slide -> 336 / (4/3) = 252dp.
        assertEquals(252f, spec.heightDp(336f), 0.01f)
        assertEquals(190, spec.minHeightDp)
        assertEquals(260, spec.maxHeightDp)
        assertEquals(spec.minHeightDp.toFloat(), spec.heightDp(120f), 0.01f)
        assertEquals(spec.maxHeightDp.toFloat(), spec.heightDp(900f), 0.01f)
        assertTrue(spec.heightDp(336f) in 190f..260f)
    }

    @Test
    fun `tablet and TV heroes keep the existing logical height caps`() {
        val tablet = HeroSpec.forDevice(DeviceType.TABLET)
        val tv = HeroSpec.forDevice(DeviceType.TV)

        assertEquals(200, tablet.minHeightDp)
        assertEquals(340, tablet.maxHeightDp)
        assertEquals(220, tv.minHeightDp)
        assertEquals(360, tv.maxHeightDp)
        assertEquals(tablet.maxHeightDp.toFloat(), tablet.heightDp(800f), 0.01f)
        assertEquals(tv.maxHeightDp.toFloat(), tv.heightDp(1076f), 0.01f)
    }

    @Test
    fun `portrait poster is preferred over a legacy cover`() {
        val movie = movie(
            coverUrl = "https://cdn/uploads/cache/cover_thumb/b.jpg",
            posterUrl = "https://cdn/uploads/cache/poster_thumb/a.jpg",
        )

        assertEquals("https://cdn/uploads/cache/poster_thumb/a.jpg", HeroSpec.artworkUrl(movie))
    }

    @Test
    fun `blank poster falls back to cover and missing both yields null`() {
        val fallback = movie(coverUrl = "https://cdn/cover.jpg", posterUrl = "   ")
        assertEquals("https://cdn/cover.jpg", HeroSpec.artworkUrl(fallback))

        val empty = movie(coverUrl = null, posterUrl = "  ")
        assertNull(HeroSpec.artworkUrl(empty))
    }

    @Test
    fun `single title is trimmed and blank titles are skipped`() {
        assertEquals("Planetes", HeroSpec.title(movie(title = "  Planetes  ")))
        assertNull(HeroSpec.title(movie(title = "   ")))
        assertNull(HeroSpec.title(movie(title = "")))
    }

    @Test
    fun `low ram image loader keeps rgb_565 after hero changes`() {
        val lowRam = imageLoaderConfig(lowRam = true)

        assertEquals(ImagePixelFormat.RGB_565, lowRam.pixelFormat)
        assertFalse(lowRam.crossfade)
        assertTrue(lowRam.memoryCachePercent < imageLoaderConfig(lowRam = false).memoryCachePercent)
    }

    private fun movie(
        coverUrl: String? = null,
        posterUrl: String? = null,
        title: String = "Planetes",
    ) = Movie(
        id = 1,
        title = title,
        posterUrl = posterUrl,
        coverUrl = coverUrl,
        year = 2026,
        imdb = 8.0,
        genres = emptyList(),
        streamUrl = null,
    )
}

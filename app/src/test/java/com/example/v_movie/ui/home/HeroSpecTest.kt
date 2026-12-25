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
    fun `poster flips to the right on TV and large screens only`() {
        // Phone and tablet portrait keep the poster on the left.
        assertFalse(HeroSpec.posterOnRight(DeviceType.PHONE, 336f))
        assertFalse(HeroSpec.posterOnRight(DeviceType.TABLET, 780f))
        // Breakpoint is 840dp of slide width; TV always swaps regardless of width.
        assertEquals(840f, HeroSpec.LARGE_SCREEN_SWAP_WIDTH_DP, 0.001f)
        assertFalse(HeroSpec.posterOnRight(DeviceType.TABLET, 839f))
        assertTrue(HeroSpec.posterOnRight(DeviceType.TABLET, 840f))
        assertTrue(HeroSpec.posterOnRight(DeviceType.TABLET, 1076f))
        assertTrue(HeroSpec.posterOnRight(DeviceType.TV, 480f))
        assertTrue(HeroSpec.posterOnRight(DeviceType.TV, 1076f))
    }

    @Test
    fun `poster column keeps 2 by 3 and never exceeds half the slide width`() {
        // Phone 360dp: 336dp slide, 252dp height -> 168dp poster (exactly 2:3, half the slide).
        assertEquals(168f, HeroSpec.posterWidthDp(336f, 252f), 0.01f)
        // TV 1080p: 1076dp slide, capped 360dp height -> 240dp poster (2:3, ~22% of the width).
        assertEquals(240f, HeroSpec.posterWidthDp(1076f, 360f), 0.01f)
        // Very tall frame is clamped to half the slide so the text panel keeps room.
        assertEquals(168f, HeroSpec.posterWidthDp(336f, 600f), 0.01f)
        assertEquals(0.5f, HeroSpec.MAX_POSTER_WIDTH_FRACTION, 0.0001f)
    }

    @Test
    fun `fade gradient follows the poster side`() {
        val leftPoster = HeroSpec.fadeStops(posterOnRight = false)
        val rightPoster = HeroSpec.fadeStops(posterOnRight = true)

        // Poster on the left: clear at 0f, opaque card colour at 1f (right edge fade).
        assertEquals(0f, leftPoster.first().second, 0.0001f)
        assertEquals(1f, leftPoster.last().second, 0.0001f)
        // Poster on the right: opaque card colour at 0f, clear at 1f (left edge fade).
        assertEquals(1f, rightPoster.first().second, 0.0001f)
        assertEquals(0f, rightPoster.last().second, 0.0001f)
        // Stops span the whole poster edge-to-edge in both directions.
        assertEquals(0f, leftPoster.first().first, 0.0001f)
        assertEquals(1f, leftPoster.last().first, 0.0001f)
        assertEquals(0f, rightPoster.first().first, 0.0001f)
        assertEquals(1f, rightPoster.last().first, 0.0001f)
        // Gradients stay monotonic so the fade is soft, never banded back and forth.
        (1 until leftPoster.size).forEach { i ->
            assertTrue(leftPoster[i].second >= leftPoster[i - 1].second)
            assertTrue(rightPoster[i].second <= rightPoster[i - 1].second)
        }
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
    fun `title uses the original name without persian parentheticals`() {
        assertEquals(
            "Mr Irrelevant",
            HeroSpec.title(movie(title = "Mr Irrelevant ( نسخه پرده ای )")),
        )
        // A purely Persian title has no Latin name: it is kept as is.
        assertEquals("فیلم", HeroSpec.title(movie(title = " فیلم ")))
    }

    @Test
    fun `screen height caps the hero on short landscape screens only`() {
        val phone = HeroSpec.forDevice(DeviceType.PHONE)

        // Portrait phone (800dp): 60% = 480dp, above the 260dp device cap -> unchanged.
        assertEquals(252f, phone.heightDp(336f, 800f), 0.01f)
        // Landscape phone (360dp): 60% = 216dp caps the 252dp frame.
        assertEquals(216f, phone.heightDp(336f, 360f), 0.01f)
        // A tiny screen never pushes the height below what the cap allows.
        assertEquals(60f, phone.heightDp(336f, 100f), 0.01f)
        // Unknown screen height applies no extra cap.
        assertEquals(252f, phone.heightDp(336f, 0f), 0.01f)
        assertEquals(0.6f, HeroSpec.MAX_HERO_HEIGHT_FRACTION, 0.0001f)
    }

    @Test
    fun `hero height on TV and phone screens`() {
        val tv = HeroSpec.forDevice(DeviceType.TV)
        val phone = HeroSpec.forDevice(DeviceType.PHONE)

        // TV 1080p (xhdpi) is 960 x 540 dp: 60% of the height = 324dp.
        assertEquals(324f, tv.heightDp(936f, 540f), 0.01f)
        // TV 720p (tvdpi) is about 961 x 541 dp.
        assertEquals(324.6f, tv.heightDp(937f, 541f), 0.01f)
        // Phone portrait 360 x 800 dp is limited by the width.
        assertEquals(252f, phone.heightDp(336f, 800f), 0.01f)
        // Phone landscape 800 x 360 dp is limited by the screen height.
        assertEquals(216f, phone.heightDp(776f, 360f), 0.01f)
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

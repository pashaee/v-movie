package com.example.v_movie.ui.home

import com.example.v_movie.core.device.DeviceType
import com.example.v_movie.domain.model.MediaMetadataParser
import com.example.v_movie.domain.model.Movie

/**
 * Sizing and content rules for the split-layout home hero banner.
 *
 * The API only serves portrait `poster_thumb` artwork (480x720, 2:3) and no landscape
 * backdrop, so the banner shows the whole poster in a 2:3 column on the left and the metadata
 * on a dark panel on the right. Height is derived from the slide width and clamped per device
 * so the banner never swallows the first screen.
 */
data class HeroSpec(
    val aspectRatio: Float,
    val minHeightDp: Int,
    val maxHeightDp: Int,
) {
    /**
     * Height of the hero frame for a slide of [availableWidthDp] width. The per-device clamp is
     * additionally capped at [MAX_HERO_HEIGHT_FRACTION] of [screenHeightDp] so the banner never
     * swallows the first screen (landscape phones); a non-positive or unknown (default) screen
     * height applies no extra cap.
     */
    fun heightDp(availableWidthDp: Float, screenHeightDp: Float = Float.POSITIVE_INFINITY): Float {
        val screenCap = if (screenHeightDp > 0f) {
            screenHeightDp * MAX_HERO_HEIGHT_FRACTION
        } else {
            Float.POSITIVE_INFINITY
        }
        val upper = minOf(maxHeightDp.toFloat(), screenCap)
        val lower = minOf(minHeightDp.toFloat(), upper)
        return (availableWidthDp / aspectRatio).coerceIn(lower, upper)
    }

    companion object {
        /** The hero may take at most this share of the screen height. */
        const val MAX_HERO_HEIGHT_FRACTION = 0.60f

        /** Real API poster size is 480x720 (portrait 2:3); the poster column keeps this ratio. */
        const val POSTER_ASPECT_RATIO = 2f / 3f

        /** Slide width at which the hero flips to text-left / poster-right (tablet landscape, TV). */
        const val LARGE_SCREEN_SWAP_WIDTH_DP = 840f

        /** Upper bound for the poster column share of the slide width so text always has room. */
        const val MAX_POSTER_WIDTH_FRACTION = 0.5f

        /**
         * Poster column width for a slide: the 2:3 ratio is anchored to the hero height, then
         * capped at [MAX_POSTER_WIDTH_FRACTION] of the slide width so no TV resolution stretches
         * or crops the artwork beyond the card.
         */
        fun posterWidthDp(availableWidthDp: Float, heroHeightDp: Float): Float =
            (heroHeightDp * POSTER_ASPECT_RATIO)
                .coerceAtMost(availableWidthDp * MAX_POSTER_WIDTH_FRACTION)
                .coerceAtLeast(0f)

        /**
         * True when the poster goes on the right and the text on the left: always on Android TV
         * and on any screen at least [LARGE_SCREEN_SWAP_WIDTH_DP] wide. Phone keeps poster-left.
         */
        fun posterOnRight(deviceType: DeviceType, availableWidthDp: Float): Boolean =
            deviceType == DeviceType.TV || availableWidthDp >= LARGE_SCREEN_SWAP_WIDTH_DP

        /**
         * Horizontal fade stops (position 0..1 across the poster, alpha of the card background).
         * Poster on the left fades its right edge; poster on the right fades its left edge.
         */
        fun fadeStops(posterOnRight: Boolean): Array<Pair<Float, Float>> =
            if (posterOnRight) {
                arrayOf(
                    0f to 1f,
                    0.3f to 0.62f,
                    0.55f to 0.18f,
                    0.8f to 0f,
                    1f to 0f,
                )
            } else {
                arrayOf(
                    0f to 0f,
                    0.2f to 0f,
                    0.45f to 0.18f,
                    0.7f to 0.62f,
                    1f to 1f,
                )
            }

        fun forDevice(deviceType: DeviceType): HeroSpec = when (deviceType) {
            DeviceType.PHONE -> HeroSpec(aspectRatio = 4f / 3f, minHeightDp = 190, maxHeightDp = 260)
            DeviceType.TABLET -> HeroSpec(aspectRatio = 16f / 9f, minHeightDp = 200, maxHeightDp = 340)
            DeviceType.TV -> HeroSpec(aspectRatio = 16f / 9f, minHeightDp = 220, maxHeightDp = 360)
        }

        /**
         * Poster first: it is the only artwork the API really returns. Cover is kept only as a
         * legacy fallback for cached/older payloads. Blank URLs are treated as missing.
         */
        fun artworkUrl(movie: Movie): String? =
            movie.posterUrl.nonBlankOrNull() ?: movie.coverUrl.nonBlankOrNull()

        /**
         * Banner title: the original (Latin) name, without Persian-only parentheticals such as
         * `Mr Irrelevant ( نسخه پرده ای )`. Blank titles yield null and the text line is skipped
         * instead of rendering an empty placeholder.
         */
        fun title(movie: Movie): String? =
            MediaMetadataParser.originalTitle(movie.title).trim().takeIf { it.isNotEmpty() }

        private fun String?.nonBlankOrNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
    }
}

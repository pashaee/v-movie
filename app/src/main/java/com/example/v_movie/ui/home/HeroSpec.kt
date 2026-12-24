package com.example.v_movie.ui.home

import com.example.v_movie.core.device.DeviceType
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
    /** Height of the hero frame for a slide of [availableWidthDp] width. */
    fun heightDp(availableWidthDp: Float): Float =
        (availableWidthDp / aspectRatio)
            .coerceIn(minHeightDp.toFloat(), maxHeightDp.toFloat())

    companion object {
        /** Real API poster size is 480x720 (portrait 2:3); the left column keeps this ratio. */
        const val POSTER_ASPECT_RATIO = 2f / 3f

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
         * Trimmed banner title. The API exposes a single `title` field (no separate Persian or
         * original title), so there is nothing to duplicate; blank titles yield null and the
         * text line is skipped instead of rendering an empty placeholder.
         */
        fun title(movie: Movie): String? = movie.title.trim().takeIf { it.isNotEmpty() }

        private fun String?.nonBlankOrNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
    }
}

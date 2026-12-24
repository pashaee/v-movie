package com.example.v_movie.domain.model

/**
 * Last playback position of a movie or an episode.
 * [contentKey] is unique per playable item ("movie_12" / "episode_345"),
 * so episodes of the same series keep separate positions.
 */
data class WatchProgress(
    val contentKey: String,
    val mediaId: Int,
    val type: CatalogType,
    val title: String,
    val streamUrl: String,
    val episodeId: Int?,
    val episodeTitle: String?,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    companion object {
        fun movieKey(movieId: Int): String = "movie_$movieId"

        fun episodeKey(episodeId: Int): String = "episode_$episodeId"
    }
}

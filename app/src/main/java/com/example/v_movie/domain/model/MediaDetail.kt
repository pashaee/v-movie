package com.example.v_movie.domain.model

/**
 * Full metadata of a movie or a series, used by the detail screen.
 * For series [sources] is empty — episodes carry their own sources instead.
 */
data class MediaDetail(
    val id: Int,
    val type: CatalogType,
    val title: String,
    val description: String?,
    val year: Int?,
    val imdb: Double?,
    val posterUrl: String?,
    val coverUrl: String?,
    val genres: List<String>,
    val sources: List<MediaSource>,
    /** Country names from the DTO `country` array (only the names, e.g. "امریکا"). */
    val countries: List<String> = emptyList(),
) {
    val isSeries: Boolean get() = type == CatalogType.SERIES

    val playableSources: List<MediaSource> get() = sources.filter { it.isPlayable }
}

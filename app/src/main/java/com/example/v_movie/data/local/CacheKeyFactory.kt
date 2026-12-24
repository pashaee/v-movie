package com.example.v_movie.data.local

import com.example.v_movie.domain.model.CatalogQuery

/**
 * Builds the unique Room cache key of a catalog page.
 * Encodes content type, genre, country, sort and page so different
 * filter combinations never overwrite each other.
 */
object CacheKeyFactory {

    private const val PREFIX = "catalog"

    fun catalogKey(query: CatalogQuery): String = buildString {
        append(PREFIX)
        append('_').append(query.type.apiValue)
        append("_g").append(query.genreId)
        append("_c").append(query.countryId)
        append('_').append(query.sort.apiValue)
        append("_p").append(query.page)
    }

    /**
     * TTL metadata key of one live TV category. Every category of the TV tab has its own
     * playlist, so the metadata entries must never overwrite each other.
     */
    fun channelMetaKey(categoryId: String): String = "${PREFIX_CHANNELS}_$categoryId"

    private const val PREFIX_CHANNELS = "channels_m3u"
}

package com.example.v_movie.core.cache

/**
 * Cache retention policy. Low-RAM devices (most Android TV boxes, old phones) keep far fewer
 * cached rows/pages and a much smaller temporary-file budget so the app never fills the
 * storage or the heap while scrolling large catalogs.
 */
data class CacheLimits(
    /** How many catalog pages (request keys) may stay in Room. Oldest pages are pruned. */
    val maxCatalogPages: Int,
    /** How many detail entries (`cached_media`) may stay in Room (LRU by `updatedAt`). */
    val maxMediaEntries: Int,
    /** How many channels of a single TV category may be cached. */
    val maxChannelsPerCategory: Int,
    /** Total size budget of the temporary files kept under the app cache directory. */
    val maxTempBytes: Long,
    /** Temp files older than this are deleted regardless of the size budget. */
    val maxTempAgeMs: Long,
)

fun cacheLimits(lowRam: Boolean): CacheLimits = if (lowRam) {
    CacheLimits(
        maxCatalogPages = LOW_RAM_MAX_CATALOG_PAGES,
        maxMediaEntries = LOW_RAM_MAX_MEDIA_ENTRIES,
        maxChannelsPerCategory = LOW_RAM_MAX_CHANNELS_PER_CATEGORY,
        maxTempBytes = LOW_RAM_MAX_TEMP_BYTES,
        maxTempAgeMs = LOW_RAM_MAX_TEMP_AGE_MS,
    )
} else {
    CacheLimits(
        maxCatalogPages = DEFAULT_MAX_CATALOG_PAGES,
        maxMediaEntries = DEFAULT_MAX_MEDIA_ENTRIES,
        maxChannelsPerCategory = DEFAULT_MAX_CHANNELS_PER_CATEGORY,
        maxTempBytes = DEFAULT_MAX_TEMP_BYTES,
        maxTempAgeMs = DEFAULT_MAX_TEMP_AGE_MS,
    )
}

const val DEFAULT_MAX_CATALOG_PAGES = 24
const val LOW_RAM_MAX_CATALOG_PAGES = 8
const val DEFAULT_MAX_MEDIA_ENTRIES = 600
const val LOW_RAM_MAX_MEDIA_ENTRIES = 200
const val DEFAULT_MAX_CHANNELS_PER_CATEGORY = 600
const val LOW_RAM_MAX_CHANNELS_PER_CATEGORY = 300
const val DEFAULT_MAX_TEMP_BYTES = 256L * 1024 * 1024
const val LOW_RAM_MAX_TEMP_BYTES = 96L * 1024 * 1024
const val DEFAULT_MAX_TEMP_AGE_MS = 7L * 24 * 60 * 60 * 1000
const val LOW_RAM_MAX_TEMP_AGE_MS = 2L * 24 * 60 * 60 * 1000

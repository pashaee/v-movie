package com.example.v_movie.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Full metadata + playable sources of a movie or series, cached while catalog pages
 * are stored so the detail screen works offline (the API has no single-item endpoint).
 */
@Entity(
    tableName = "cached_media",
    // The LRU pruning orders the whole table by updatedAt (newest kept), so it gets an index.
    indices = [Index(value = ["updatedAt"])],
)
data class CachedMediaEntity(
    @PrimaryKey val mediaKey: String,
    val mediaId: Int,
    val type: String,
    val title: String,
    val description: String?,
    val year: Int?,
    val imdb: Double?,
    val posterUrl: String?,
    val coverUrl: String?,
    val genres: String,
    val sourcesJson: String,
    val updatedAt: Long,
    /** Country names joined by "|" (added in schema v5). */
    val countries: String = "",
)

package com.example.v_movie.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Cached copy of a movie list entry. [cacheKey] identifies the request
 * (sort + genre + page) so different pages never overwrite each other.
 */
@Entity(
    tableName = "cached_movies",
    indices = [
        // Page read (WHERE cacheKey ORDER BY position) and the page pruning GROUP BY cacheKey.
        Index(value = ["cacheKey", "position"]),
        // Title look-up used to recover a missing detail entry (WHERE id AND type).
        Index(value = ["id", "type"]),
    ],
)
data class CachedMovieEntity(
    @PrimaryKey val cacheId: String,
    val cacheKey: String,
    val position: Int,
    val id: Int,
    val title: String,
    val posterUrl: String?,
    val coverUrl: String?,
    val year: Int?,
    val imdb: Double?,
    val genres: String,
    val streamUrl: String?,
    @ColumnInfo(defaultValue = "movie") val type: String = "movie",
)
